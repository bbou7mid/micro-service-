# PeerLearn — MS1 Auth (`ms1-auth`)

Microservice d'authentification et de gestion des comptes de la plateforme **PeerLearn** (ESPRIT MT-41 — *Applications Web Distribuées*).

Ce service est conçu pour fonctionner **de façon autonome dès aujourd'hui** (avec MySQL XAMPP ou en mode H2 mémoire sans installation), tout en étant prêt à s'intégrer avec **Keycloak**, **RabbitMQ**, **Eureka**, **API Gateway** et **Docker Compose** uniquement par variables d'environnement.

---

## 1. Prérequis

- **Java 17** (JDK 17)
- **Maven 3.9+**
- **MySQL / MariaDB** (XAMPP) sur `localhost:3306` (base `peerlearn_auth` créée automatiquement) — *ou utiliser le profil `h2` pour démarrer sans MySQL*.

---

## 2. Lancement en local

### Avec MySQL (profil `dev` par défaut)
```bash
cd ms1-auth
mvn spring-boot:run
```

### Sans MySQL (profil `h2`)
```bash
cd ms1-auth
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

### Vérification des tests automatisés (H2 en mode MySQL)
```bash
cd ms1-auth
mvn clean verify
```

### URLs utiles
- **Swagger UI** : [http://localhost:8081/swagger-ui.html](http://localhost:8081/swagger-ui.html)
- **OpenAPI JSON** : [http://localhost:8081/v3/api-docs](http://localhost:8081/v3/api-docs)
- **Actuator Health** : [http://localhost:8081/actuator/health](http://localhost:8081/actuator/health)

---

## 3. Comptes de démonstration (`dev` / `h2`)

Au démarrage avec `auth.seed.enabled=true`, 5 comptes sont créés si la table `accounts` est vide :

| Email | Mot de passe | Rôle | Statut (`enabled`) |
|---|---|---|---|
| `admin@peerlearn.tn` | `admin123` | `ADMIN` | `true` |
| `teacher@peerlearn.tn` | `teacher123` | `TEACHER` | `true` |
| `student1@peerlearn.tn` | `student123` | `STUDENT` | `true` |
| `student2@peerlearn.tn` | `student123` | `STUDENT` | `true` |
| `disabled@peerlearn.tn` | `student123` | `STUDENT` | `false` |

---

## 4. API REST (`/api/auth`)

| Verbe | Endpoint | Codes HTTP | Accès | Description |
|---|---|---|---|---|
| `POST` | `/api/auth/register` | `201`, `400`, `403` (rôle ADMIN refusé), `409` | Public | Crée un compte (`Account`), provisionne Keycloak (si activé) et publie `AccountRegistered` |
| `POST` | `/api/auth/login` | `200`, `401`, `403` | Public | Authentifie l'utilisateur et retourne un JWT (`403` si le compte est désactivé) |
| `POST` | `/api/auth/password/forgot` | `202`, `400` | Public | Envoie par e-mail (SMTP) un lien pour choisir un nouveau mot de passe ; répond `202` même si l'adresse est inconnue |
| `POST` | `/api/auth/password/reset` | `204`, `400` | Public | Change le mot de passe (MS1 et Keycloak) avec le lien reçu, valable 15 minutes et une seule fois |
| `GET` | `/api/auth/me` | `200`, `401` | Authentifié | Retourne le compte courant (via `Authorization: Bearer <jwt>` ou headers `X-User-*`) |
| `GET` | `/api/auth/accounts?role=&page=&size=` | `200`, `403` | `ADMIN` | Liste paginée des comptes avec filtre optionnel par `role` |
| `PUT` | `/api/auth/accounts/{id}/role` | `200`, `403`, `404` | `ADMIN` | Modifie le rôle (`STUDENT`, `TEACHER`, `ADMIN`) et synchronise Keycloak |
| `PATCH` | `/api/auth/accounts/{id}/status` | `200`, `403`, `404` | `ADMIN` | Active ou désactive un compte (`enabled`) |

---

## 5. Événement RabbitMQ produit

- **Exchange** : `peerlearn.events` (type `topic`, durable)
- **Routing key** : `AccountRegistered` (consommé par **MS2 Profile** sur la queue `profile.account-registered`)
- **Payload JSON** :
```json
{
  "accountId": 1,
  "keycloakId": "550e8400-e29b-41d4-a716-446655440000",
  "email": "yasmine.benali@esprit.tn",
  "fullName": "Yasmine Ben Ali",
  "role": "STUDENT",
  "registeredAt": "2026-12-06T12:00:00"
}
```

---

## 6. Variables de configuration

| Variable d'environnement | Défaut | Description |
|---|---|---|
| `SERVER_PORT` | `8081` | Port HTTP du service |
| `SPRING_PROFILES_ACTIVE` | `dev` | `dev` (MySQL), `h2` (mémoire), `docker` |
| `DB_URL` | `jdbc:mysql://localhost:3306/peerlearn_auth?...` | URL JDBC MySQL |
| `DB_USER` / `DB_PASSWORD` | `root` / *(vide)* | Identifiants MySQL |
| `EUREKA_ENABLED` | `false` | Active l'enregistrement Eureka (`auth`) |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | URL Eureka Server |
| `AUTH_MESSAGING_ENABLED` | `false` | Active la publication RabbitMQ |
| `RABBIT_HOST` / `RABBIT_PORT` | `localhost` / `5672` | Connexion RabbitMQ |
| `AUTH_KEYCLOAK_ENABLED` | `false` | `false` = JWT HS256/BCrypt autonome, `true` = Keycloak `:8180` |
| `KEYCLOAK_URL` / `KEYCLOAK_REALM` | `http://localhost:8180` / `peerlearn` | Serveur et realm Keycloak |
| `KEYCLOAK_CLIENT_ID` / `KEYCLOAK_CLIENT_SECRET` | `peerlearn-app` / *(vide)* | Client OIDC Keycloak |
| `AUTH_JWT_SECRET` | *(clé dev)* | Secret HMAC-SHA256 pour le mode autonome |
