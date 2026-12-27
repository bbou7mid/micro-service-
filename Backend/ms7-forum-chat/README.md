# MS7 · forum-chat, ancienne version Java (:8087)

> Le projet utilise maintenant la version Node.js : `../ms7-forum-node`. Celle-ci est gardée en secours.

Service commun du groupe : questions, réponses, votes, modération et chat par cours.
Base : **MongoDB** (`peerlearn_forum`, collections `questions`, `answers`, `chat_messages`, `known_courses`).

| Verbe | Endpoint | Codes | Règle |
|---|---|---|---|
| POST | `/api/forum/questions` | 201, 400, 401, 403, 503 | STUDENT ou TEACHER ; le cours doit exister dans MS3 |
| GET | `/api/forum/questions?courseId=&page=&size=` | 200, 400 | les plus récentes d'abord |
| GET | `/api/forum/questions/{id}` | 200, 404 | question et réponses (acceptée, puis plus votées) |
| POST | `/api/forum/questions/{id}/answers` | 201, 400, 404 | |
| POST | `/api/forum/answers/{id}/vote` | 200, 403, 404, 409 | un seul vote par personne, pas pour sa propre réponse |
| PATCH | `/api/forum/answers/{id}/accept` | 200, 403, 404 | auteur de la question seulement |
| DELETE | `/api/forum/questions/{id}` | 204, 403, 404 | TEACHER ou ADMIN |
| GET | `/api/forum/chat/{courseId}/messages?limit=` | 200 | historique du chat |
| WS | `/ws` | 101 | STOMP, voir ci-dessous |

**Chat** : trame `CONNECT` avec l'en-tête `Authorization: Bearer <jeton>`, abonnement à `/topic/chat/{courseId}`,
envoi de `{"content":"..."}` vers `/app/chat/{courseId}`. L'auteur vient du jeton, jamais du message.
Le cours doit exister dans MS3, sinon la connexion au chat est fermée.

**Communication**
- MS3 (OpenFeign) : le cours existe-t-il ? Si MS3 est arrêté, MS7 accepte les cours déjà annoncés par `CourseCreated`, sinon 503.
- MS6 (RabbitMQ) : chaque question publie `PostCreated`. Si RabbitMQ est arrêté, l'événement reste en base et part plus tard.

**Swagger** : http://localhost:8087/swagger-ui.html

**Configuration** : `config-repo/forum-chat.properties` (Config Server), sinon `application.properties`. Mesures : `/actuator/prometheus`.

**Tests** : `mvn test`. Ils utilisent un vrai MongoDB lancé par Testcontainers, donc Docker doit être démarré (sinon ils sont ignorés).
