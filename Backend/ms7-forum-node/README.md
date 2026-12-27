# MS7 · forum-chat en Node.js (:8087)

Service commun du groupe : questions, réponses, votes, modération et chat par cours.
Écrit en **Node.js 22** avec Express, alors que les autres services sont en Java. Base : **MongoDB** (`peerlearn_forum`).

| Verbe | Endpoint | Codes | Règle |
|---|---|---|---|
| POST | `/api/forum/questions` | 201, 400, 401, 403, 503 | STUDENT ou TEACHER ; le cours doit exister dans MS3 |
| GET | `/api/forum/questions?courseId=&page=&size=` | 200, 400 | les plus récentes d'abord |
| GET | `/api/forum/questions/{id}` | 200, 404 | question et réponses (acceptée, puis plus votées) |
| POST | `/api/forum/questions/{id}/answers` | 201, 400, 404 | |
| POST | `/api/forum/answers/{id}/vote` | 200, 403, 404, 409 | un seul vote par personne, pas pour sa propre réponse |
| PATCH | `/api/forum/answers/{id}/accept` | 200, 403, 404 | auteur de la question seulement |
| DELETE | `/api/forum/questions/{id}` | 204, 403, 404 | TEACHER ou ADMIN |
| GET | `/api/forum/chat/{courseId}/messages?limit=` | 200, 400 | historique du chat |
| WS | `/ws` | 101 | STOMP, voir ci-dessous |

**Chat** : trame `CONNECT` avec l'en-tête `Authorization: Bearer <jeton>`, abonnement à `/topic/chat/{courseId}`,
envoi de `{"content":"..."}` vers `/app/chat/{courseId}`. L'auteur vient du jeton, jamais du message.
Le cours doit exister dans MS3, sinon la connexion est fermée.

## Les fichiers

| Fichier | Rôle |
|---|---|
| `src/server.js` | Démarre tout, et arrête tout proprement |
| `src/app.js` | Les adresses REST et les erreurs |
| `src/forum.js` | Les règles : question, vote, réponse acceptée |
| `src/chat.js`, `src/stomp.js` | Le chat en direct |
| `src/auth.js` | Vérifie le jeton Keycloak |
| `src/courses.js` | Demande à MS3 si le cours existe |
| `src/events.js` | RabbitMQ : envoie `PostCreated`, reçoit `CourseCreated` |
| `src/eureka.js` | Inscription dans Eureka |
| `src/config.js` | Lit le Config Server |

## Pannes

- **MS3 arrêté** : un cours déjà annoncé par `CourseCreated` est accepté, sinon 503.
- **RabbitMQ arrêté** : la question est gardée dans MongoDB et `PostCreated` part plus tard.
- **Config Server arrêté** : MS7 démarre avec ses propres valeurs.
- **Eureka redémarré** : MS7 s'inscrit de nouveau tout seul.

## Lancer et tester

Avec tout le projet : `docker compose up -d --build`. Swagger : http://localhost:8087/swagger-ui.html

Tests (MongoDB doit être démarré) : `npm install`, puis `npm test`. Ils utilisent une base jetable, supprimée à la fin.

L'ancienne version Java est dans `ms7-forum-chat`. Pour la remettre :
```
docker compose -f docker-compose.yml -f docker-compose.ms7-java.yml up -d --build ms7-forum-chat
```
