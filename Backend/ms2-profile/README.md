# MS2 – Profile (PeerLearn)

Microservice **Spring Boot 3.3 / Java 17 / MySQL / RabbitMQ**, port **8082**, nom Eureka `profile`.
Conforme à la présentation (slides 15-16) : profils étudiants, matières (besoins / points forts),
disponibilités, réputation des tuteurs.

## Modèle
`StudentProfile` (accountId, fullName, level, rating, ratingCount) —
`ProfileSubject` (courseId, type `NEED` | `STRENGTH`) — `Availability` (dayOfWeek, startTime, endTime).
Aucune clé étrangère entre services : `accountId` (MS1) et `courseId` (MS3) sont de simples références.
`SessionRating` (interne) mémorise les sessions déjà notées pour rendre le calcul idempotent.

## Endpoints
| Verbe | Endpoint | Codes |
|---|---|---|
| POST | /api/profiles | 201, 400, 403, 409 |
| GET | /api/profiles/{id} | 200, 404 |
| PUT | /api/profiles/{id} | 200, 400, 403, 404 |
| POST | /api/profiles/{id}/subjects | 201, 400, 403, 404 |
| POST | /api/profiles/{id}/availabilities | 201, 400, 403, 404 |
| GET | /api/profiles/tutors?courseId= | 200 (400 si `courseId` absent) |
| GET | /api/profiles/{id}/reputation | 200, 404 |
| GET | /api/profiles/by-account/{accountId} | 200, 404 — *extra*, utile au front (il ne connaît que l'accountId) |

Tous les endpoints exigent une identité (sinon **401**). Rôles : STUDENT, TEACHER, ADMIN (aucune restriction de rôle dans la spec MS2).

Règles :
- Chacun ne modifie que son propre profil (sinon 403), sauf l'administrateur.
- `POST /api/profiles` : `accountId` facultatif (par défaut le compte de l'appelant) ; 409 si le compte a déjà un profil
  (le profil est normalement créé automatiquement par l'événement `AccountRegistered`, il se complète alors avec `PUT`).
- `subjects` : idempotent (redéclarer la même matière + type ne crée pas de doublon) ; `type` inconnu → 400.
- `availabilities` : `dayOfWeek` = MONDAY..SUNDAY (insensible à la casse), `endTime` > `startTime`, sinon 400.
- `tutors` : profils ayant la matière en `STRENGTH`, **triés par note décroissante** (puis nombre de notes, puis id).
- La note d'un tuteur est la **moyenne** des évaluations reçues (arrondie à 2 décimales).

## Messagerie (exchange topic durable `peerlearn.events`)
| Sens | Événement | Routing key | Queue |
|---|---|---|---|
| Consomme | AccountRegistered (MS1) | `AccountRegistered` | `profile.account-registered` |
| Consomme | SessionRated (MS4) | `SessionRated` | `profile.session-rated` |

```json
// AccountRegistered (publié par MS1) → crée un profil vide si role = STUDENT (idempotent)
{ "accountId": 12, "keycloakId": "uuid", "email": "a@b.tn", "fullName": "Alice", "role": "STUDENT", "registeredAt": "2026-04-14T09:00:00" }
// SessionRated (publié par MS4) → met à jour rating / ratingCount du tuteur
{ "sessionId": 5, "tutorId": 3, "rating": 4, "ratedAt": "2026-04-14T09:00:00" }
```
**Contrat important pour MS4** : `tutorId` = **id du profil MS2** (celui renvoyé par `/api/profiles/tutors`), pas l'accountId.
Une même `sessionId` n'est comptée qu'une fois ; un événement invalide ou un tuteur inconnu est ignoré (loggué, jamais remis en boucle).

## Sécurité
JWT PeerLearn HS256 (secret partagé `AUTH_JWT_SECRET`, claims `accountId`, `role`, `realm_access.roles`)
**ou** en-têtes `X-User-Id` / `X-User-Role` / `X-User-Email` propagés par l'API Gateway.

## Lancer
```bash
mvn test                       # 31 tests, base H2 en mémoire, sans RabbitMQ
mvn spring-boot:run            # http://localhost:8082  —  Swagger : /swagger-ui.html
```
RabbitMQ et Eureka sont **optionnels** en local (`PROFILE_MESSAGING_ENABLED=false`, `EUREKA_ENABLED=false` par défaut).
Pour consommer les événements : `docker compose -f docker-compose.dev.yml up -d` puis `PROFILE_MESSAGING_ENABLED=true mvn spring-boot:run`.
Scénario de requêtes : `samples/requests.http`.

## Variables d'environnement
`SERVER_PORT`, `DB_URL` (MySQL avec Docker, fichier H2 par défaut), `DB_USER`, `DB_PASSWORD`, `RABBIT_HOST`, `RABBIT_PORT`, `RABBIT_USER`, `RABBIT_PASS`,
`EUREKA_ENABLED`, `EUREKA_URL`, `PROFILE_MESSAGING_ENABLED`, `AUTH_JWT_SECRET`, `AUTH_KEYCLOAK_ENABLED`.
