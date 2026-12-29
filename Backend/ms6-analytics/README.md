# PeerLearn — MS6 Analytics (`ms6-analytics`)

Microservice d'analytique de la plateforme de tutorat entre étudiants **PeerLearn** (ESPRIT MT-41 — *Applications Web Distribuées*).

Ce service est conçu pour fonctionner **de façon autonome dès aujourd'hui** avec uniquement MySQL (XAMPP), tout en étant prêt à s'intégrer à l'infrastructure complète du groupe (API Gateway, Eureka, RabbitMQ, Keycloak, Docker Compose) **uniquement par configuration**, sans réécriture de code.

---

## 1. Prérequis

- **Java 17** (JDK 17)
- **Maven 3.9+**
- **XAMPP** avec le service **MySQL / MariaDB** démarré sur `localhost:3306` (utilisateur `root`, mot de passe vide par défaut).
  > La base de données `peerlearn_analytics` est créée automatiquement au premier démarrage (`createDatabaseIfNotExist=true`).

---

## 2. Lancement en local (mode autonome `dev`)

### Via Maven
```bash
cd ms6-analytics
mvn spring-boot:run
```

### Via IntelliJ IDEA
1. Ouvrir le dossier `ms6-analytics` comme projet Maven.
2. Vérifier que le SDK du projet est **Java 17**.
3. Lancer la classe `com.peerlearn.analytics.AnalyticsApplication`.
   Le profil actif par défaut est `dev` : les tables sont créées/mises à jour automatiquement (`ddl-auto=update`) et un jeu de données de démonstration est inséré si la base est vide.

### Vérification des tests automatisés (sans MySQL)
Les tests utilisent **H2 en mode MySQL** :
```bash
mvn clean verify
```

### URLs utiles
- **Swagger UI** : [http://localhost:8086/swagger-ui.html](http://localhost:8086/swagger-ui.html)
- **OpenAPI JSON** : [http://localhost:8086/v3/api-docs](http://localhost:8086/v3/api-docs)
- **Actuator Health** : [http://localhost:8086/actuator/health](http://localhost:8086/actuator/health)
- **Actuator Info** : [http://localhost:8086/actuator/info](http://localhost:8086/actuator/info)

---

## 3. Variables de configuration

| Variable d'environnement | Défaut | Description |
|---|---|---|
| `SERVER_PORT` | `8086` | Port HTTP du microservice |
| `SPRING_PROFILES_ACTIVE` | `dev` | Profil Spring actif (`dev` ou `docker`) |
| `DB_URL` | `jdbc:mysql://localhost:3306/peerlearn_analytics?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` | URL JDBC MySQL |
| `DB_USER` | `root` | Utilisateur MySQL |
| `DB_PASSWORD` | *(vide)* | Mot de passe MySQL |
| `EUREKA_ENABLED` | `false` | Active l'enregistrement dans Eureka |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | URL du serveur Eureka |
| `ANALYTICS_MESSAGING_ENABLED` | `false` | Active les listeners RabbitMQ |
| `RABBIT_HOST` | `localhost` | Hôte RabbitMQ |
| `RABBIT_PORT` | `5672` | Port AMQP RabbitMQ |
| `RABBIT_USER` | `guest` | Utilisateur RabbitMQ |
| `RABBIT_PASS` | `guest` | Mot de passe RabbitMQ |
| `ANALYTICS_SECURITY_MODE` | `header` | Mode d'extraction de l'utilisateur (`header` par défaut, `jwt` lors de l'intégration Keycloak) |
| `ANALYTICS_SEED_ENABLED` | `true` (en `dev`) | Active le seed automatique au démarrage si la base est vide |

---

## 4. API REST (`/api/analytics`)

| Verbe | Endpoint | Codes HTTP | Accès (`X-User-Role`) | Description |
|---|---|---|---|---|
| `GET` | `/api/analytics/students/{id}/progress` | `200`, `400`, `403`, `404` | `STUDENT` (la sienne), `TEACHER`, `ADMIN` | Progression d'un étudiant (quiz, séances, forum, détail par cours, tendance sur les 3 derniers quiz) |
| `GET` | `/api/analytics/courses/{id}` | `200`, `400`, `403`, `404` | `STUDENT`, `TEACHER`, `ADMIN` | Statistiques d'un cours (séances, score moyen, taux de réussite, étudiants actifs, posts, tuteurs) |
| `GET` | `/api/analytics/dashboard` | `200`, `403` | `TEACHER`, `ADMIN` | Tableau de bord global + persistance/mise à jour des `Indicator` |
| `GET` | `/api/analytics/top-tutors?limit=5&courseId=` | `200`, `400` | Public | Classement des meilleurs tuteurs (avec filtre optionnel par cours) |
| `GET` | `/api/analytics/weekly-report?weekStart=YYYY-MM-DD` | `200`, `400`, `403` | `TEACHER`, `ADMIN` | Rapport hebdomadaire (lundi à dimanche) des séances, quiz, forum et meilleur tuteur |

### Formule de classement des tuteurs (`/top-tutors`)
Seuls les tuteurs ayant au moins une séance complétée (`completedAt != null`) sont classés :

```text
score = avgRating * 0.7 + (min(sessionsCompleted, 10) / 10.0 * 5.0) * 0.3
```

- **Tri** : `score` décroissant, puis `sessionsCompleted` décroissant en cas d'égalité (tie-breaker), puis `tutorId` croissant.
- Si un tuteur n'a pas encore reçu d'évaluation, `avgRating = 0.0`.

---

## 5. Contrats d'événements RabbitMQ (à confirmer avec l'équipe)

- **Exchange** : `peerlearn.events` (type `topic`, durable)
- **3 queues durables** (une par microservice producteur) :
  - `analytics.session-events` ← routing keys `SessionCompleted`, `SessionRated` (MS4 Tutoring)
  - `analytics.quiz-submitted` ← routing key `QuizSubmitted` (MS5 Assessment)
  - `analytics.post-created` ← routing key `PostCreated` (MS7 Forum-Chat)
- **Format** : JSON (`Jackson2JsonMessageConverter`), dates au format ISO-8601 (`yyyy-MM-dd'T'HH:mm:ss`).
- **Idempotence & résilience** : chaque événement possède un identifiant unique (`sessionId`, `attemptId`, `postId`). Les doublons sont ignorés, les événements `SessionRated` reçus avant `SessionCompleted` créent une ligne partielle fusionnée ensuite, et les payloads invalides sont logués et rejetés sans boucle infinie de requeue.

### Payloads attendus

**`SessionCompleted`** (MS4)
```json
{
  "sessionId": 1001,
  "tutorId": 201,
  "studentId": 101,
  "courseId": 1,
  "durationMin": 60,
  "completedAt": "2026-11-30T14:30:00"
}
```

**`SessionRated`** (MS4)
```json
{
  "sessionId": 1001,
  "tutorId": 201,
  "rating": 5,
  "ratedAt": "2026-11-30T15:00:00"
}
```

**`QuizSubmitted`** (MS5)
```json
{
  "attemptId": 5001,
  "quizId": 10,
  "studentId": 101,
  "courseId": 1,
  "score": 85.5,
  "passed": true,
  "submittedAt": "2026-11-30T16:15:00"
}
```

**`PostCreated`** (MS7 — `postId` est un `String` ObjectId MongoDB)
```json
{
  "postId": "674a1b2c3d4e5f0001a2b3c4",
  "authorId": 101,
  "courseId": 1,
  "createdAt": "2026-11-30T17:00:00"
}
```

---

## 6. Outils de développement (`Dev tools`, profil `dev` uniquement)

Disponibles dans Swagger sous le tag **Dev tools** pour tester sans RabbitMQ ni les autres microservices :
- `POST /api/dev/events/session-completed` → `202 Accepted`
- `POST /api/dev/events/session-rated` → `202 Accepted`
- `POST /api/dev/events/quiz-submitted` → `202 Accepted`
- `POST /api/dev/events/post-created` → `202 Accepted`
- `POST /api/dev/seed` → génère ~4 tuteurs, 5 cours, 8 étudiants, 40 séances, 50 tentatives de quiz, 25 posts forum
- `DELETE /api/dev/reset` → vide toutes les tables

---

## 7. Scénario de test Swagger (pas à pas)

Ouvrir **[http://localhost:8086/swagger-ui.html](http://localhost:8086/swagger-ui.html)** :

> Dans Swagger, l’identité vient du jeton : `POST /api/auth/login` (MS1), puis bouton **Authorize**. Les en-têtes `X-User-*` cités ci-dessous servent seulement en mode autonome, sans Keycloak, avec `requests.http`.

1. **Vérifier le démarrage** : ouvrir `/actuator/health` → statut `UP`.
2. **Seeder la base** (`Dev tools` → `POST /api/dev/seed`) → `200 OK` avec `sessionsSeeded: 40, quizzesSeeded: 50, forumPostsSeeded: 25`.
3. **Top tuteurs** (`Analytics` → `GET /api/analytics/top-tutors`, `limit=5`) → `200 OK`, classement ordonné par `score` décroissant (tuteur `201` en rang 1).
4. **Contrôle d'accès sur le Dashboard** (`Analytics` → `GET /api/analytics/dashboard`) :
   - Sans `X-User-Role` → `403 Forbidden`
   - Avec `X-User-Role: STUDENT` → `403 Forbidden`
   - Avec `X-User-Role: TEACHER` → `200 OK` avec totaux globaux, `sessionsPerCourse` et `top3Tutors`
5. **Progression d'un étudiant** (`GET /api/analytics/students/{id}/progress`, `X-User-Role: STUDENT`, `X-User-Id` : le même numéro que `{id}`) :
   - `id = 101` → `200 OK` avec statistiques, détail par cours et `trend`
   - `id = 9999` → `404 Not Found`
6. **Statistiques d'un cours** (`GET /api/analytics/courses/{id}`, `X-User-Role: TEACHER`) :
   - `id = 1` → `200 OK`
   - `id = 9999` → `404 Not Found`
7. **Simulation d'événements temps réel** :
   - Exécuter `POST /api/dev/events/session-completed` (`sessionId: 9001, studentId: 101, tutorId: 201, courseId: 1, durationMin: 60`) → `202 Accepted`
   - Exécuter `POST /api/dev/events/quiz-submitted` (`attemptId: 9001, studentId: 101, courseId: 1, score: 95, passed: true`) → `202 Accepted`
   - Relancer `GET /api/analytics/students/101/progress` → vérifier que `sessionCount`, `totalTutoringMinutes` et `quizzesTaken` ont augmenté.
8. **Rapport hebdomadaire** (`GET /api/analytics/weekly-report`, `X-User-Role: TEACHER`) :
   - Sans paramètre `weekStart` → `200 OK` (semaine courante du lundi au dimanche)
   - Avec `weekStart = 2026-11-23` → `200 OK`
   - Avec `weekStart = 30-11-2026` → `400 Bad Request`

Un fichier prêt à l'emploi [`requests.http`](requests.http) (format IntelliJ HTTP Client) reprend ce scénario.

---

## 8. Intégration avec le groupe

Lorsque l'infrastructure commune (Gateway, Eureka, RabbitMQ, Keycloak, Docker Compose) est prête :

1. **Profil Docker** : lancer le conteneur avec `SPRING_PROFILES_ACTIVE=docker` (utilise `application-docker.properties`).
2. **Eureka** : `EUREKA_ENABLED=true` et `EUREKA_URL=http://eureka-server:8761/eureka/`. Le service s'enregistre sous le nom `analytics`.
3. **API Gateway** : configurer la route dans `api-gateway` :
   - Préfixe : `/api/analytics/**`
   - Cible : `lb://analytics`
4. **RabbitMQ** : `ANALYTICS_MESSAGING_ENABLED=true` et `RABBIT_HOST=rabbitmq`. Les 3 queues et bindings sur `peerlearn.events` sont déclarés automatiquement.
5. **Sécurité Keycloak (JWT, realm `peerlearn` sur `:8180`)** :
   - Ajouter `spring-boot-starter-oauth2-resource-server` dans `pom.xml`.
   - Créer une implémentation `JwtCurrentUserProvider` (annotée `@ConditionalOnProperty(name = "analytics.security.mode", havingValue = "jwt")`) lisant le `SecurityContextHolder` (rôles `STUDENT`, `TEACHER`, `ADMIN` depuis `realm_access.roles` du JWT Keycloak).
   - Passer `ANALYTICS_SECURITY_MODE=jwt`. Aucun contrôleur n'a besoin d'être modifié grâce à l'abstraction `CurrentUserProvider`.
