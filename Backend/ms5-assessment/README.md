# MS5 - Assessment (quiz, correction automatique, scores) - port 8085

Base `peerlearn_assessment` dans le MySQL de XAMPP (port 3306) : demarrer MySQL avant MS5. H2 sert aux tests.

## Lancer
Seul : `.\mvnw.cmd spring-boot:run` puis http://localhost:8085/swagger-ui.html
Plateforme : `docker compose up -d --build` depuis le dossier parent.

Configuration : `config-repo/assessment.properties` (Config Server), sinon `application.properties`. Mesures : `/actuator/prometheus`.

Memes profils que MS1 et MS6 : `dev` (par defaut) et `docker`. Quiz d'exemple : `ASSESSMENT_SEED_ENABLED`.

## API (Bearer JWT obligatoire, obtenu par POST /api/auth/login)
| Verbe | Endpoint | Qui | Codes |
|---|---|---|---|
| POST | /api/quizzes | TEACHER, ADMIN | 201, 400, 403 |
| GET | /api/quizzes?courseId=&difficulty=&page=&size= | connecte | 200, 400 |
| PUT | /api/quizzes/{id} | auteur, ADMIN | 200, 400, 403, 404, 409 |
| DELETE | /api/quizzes/{id} | auteur, ADMIN | 204, 403, 404, 409 |
| GET | /api/quizzes/{id} | connecte | 200, 404 |
| POST | /api/quizzes/{id}/attempts | STUDENT, ADMIN | 201, 400, 404, 409 |
| GET | /api/students/{id}/results | lui-meme, TEACHER, ADMIN | 200, 403, 404 |

- Le chronometre demarre au premier `GET /api/quizzes/{id}` de l'etudiant. Soumettre sans avoir ouvert le quiz donne 409.
- Corps d'une tentative : `{"answers":[{"questionId":1,"answer":"..."}]}`. L'etudiant vient du jeton.
- Reussite a partir de 50 %, une seule tentative par quiz.

## Integration (`INTEGRATION_MODE=integrated`)
- OpenFeign vers `course-resource` : `GET /api/courses/{id}/exists` (503 si MS3 est injoignable et le cours inconnu).
- Publie `QuizSubmitted` sur `peerlearn.events` (consomme par MS6). Renvoye toutes les 5 s tant que RabbitMQ ne l'a pas confirme.
- Consomme `CourseCreated` (queue `assessment.course-created`).

## Non couvert
Mode Keycloak : le jeton doit contenir le claim `accountId`.
