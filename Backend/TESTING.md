# Guide de test — PeerLearn (MS1 à MS7, gateway, Eureka, Keycloak)

Prérequis : JDK 17+, Maven 3.9+, Docker Desktop. Tout se lance depuis la racine `peerland-ms1/`.

## 1. Tests automatiques (sans Docker, bases H2 en mémoire)
```bash
for m in eureka-server api-gateway ms1-auth ms2-profile ms6-analytics; do (cd $m && mvn -q test) || echo "ÉCHEC $m"; done
```
Attendu : aucun « ÉCHEC ». MS2 = 31 tests (7 endpoints + événements). Sous Windows PowerShell, lancer `mvn test` dans chaque dossier.

## 2. Pile complète
```bash
docker compose up -d --build
docker compose ps                      # tout doit être Up (mysql, mongodb, rabbitmq et keycloak : healthy)
```
Eureka http://localhost:8761 doit lister **API-GATEWAY, AUTH, PROFILE, COURSE-RESOURCE, TUTORING, ASSESSMENT, ANALYTICS, FORUM-CHAT** (≈ 1 min).
RabbitMQ http://localhost:15672 (guest/guest) → onglet Queues : `profile.account-registered`, `profile.session-rated`,
`analytics.session-events`, `analytics.quiz-submitted`, `analytics.post-created`.

## 3. Scénario de bout en bout (via la gateway :8080)
```bash
G=http://localhost:8080; J='Content-Type: application/json'

# 3.1 MS1 : inscription (déclenche AccountRegistered) puis login
curl -s -X POST $G/api/auth/register -H "$J" -d '{"email":"tuteur@esprit.tn","password":"secret123","fullName":"Tuteur Un","role":"STUDENT"}'
TOKEN=$(curl -s -X POST $G/api/auth/login -H "$J" -d '{"email":"tuteur@esprit.tn","password":"secret123"}' | jq -r .accessToken)
ACC=$(curl -s $G/api/auth/me -H "Authorization: Bearer $TOKEN" | jq -r .id)
A="Authorization: Bearer $TOKEN"

# 3.2 MS2 : le profil a été créé AUTOMATIQUEMENT par l'événement (attendre 1-2 s)
PID=$(curl -s $G/api/profiles/by-account/$ACC -H "$A" | jq -r .id); echo "profil=$PID"      # 200, fullName "Tuteur Un"

# 3.3 MS2 : matière maîtrisée + disponibilité + tuteurs
curl -s -X POST $G/api/profiles/$PID/subjects -H "$A" -H "$J" -d '{"courseId":10,"type":"STRENGTH"}'          # 201
curl -s -X POST $G/api/profiles/$PID/availabilities -H "$A" -H "$J" -d '{"dayOfWeek":"MONDAY","startTime":"14:00","endTime":"16:00"}'   # 201
curl -s "$G/api/profiles/tutors?courseId=10" -H "$A" | jq '.[].fullName'                                     # ["Tuteur Un"]

# 3.4 MS2 + MS6 : événement SessionRated publié comme le ferait MS4
pub(){ curl -s -u guest:guest -H 'content-type:application/json' -X POST \
  http://localhost:15672/api/exchanges/%2F/peerlearn.events/publish \
  -d "{\"properties\":{\"content_type\":\"application/json\"},\"routing_key\":\"$1\",\"payload\":$(jq -Rn --arg p "$2" '$p'),\"payload_encoding\":\"string\"}"; }
pub SessionRated "{\"sessionId\":1,\"tutorId\":$PID,\"rating\":5,\"ratedAt\":\"2026-12-07T10:00:00\"}"      # {"routed":true}
pub SessionRated "{\"sessionId\":1,\"tutorId\":$PID,\"rating\":1,\"ratedAt\":\"2026-12-07T10:00:00\"}"      # rejoué : ignoré
pub SessionRated "{\"sessionId\":2,\"tutorId\":$PID,\"rating\":4,\"ratedAt\":\"2026-12-07T11:00:00\"}"
sleep 2
curl -s $G/api/profiles/$PID/reputation -H "$A"      # rating 4.5, ratingCount 2  (la session 1 n'est comptée qu'une fois)

# 3.5 MS6 : séance terminée + tableau de bord (compte enseignant créé par le seed MS1)
pub SessionCompleted "{\"sessionId\":1,\"tutorId\":$PID,\"studentId\":99,\"courseId\":10,\"durationMin\":60,\"completedAt\":\"2026-12-07T10:00:00\"}"
sleep 2
curl -s "$G/api/analytics/top-tutors" | jq
T=$(curl -s -X POST $G/api/auth/login -H "$J" -d '{"email":"teacher@peerlearn.tn","password":"teacher123"}' | jq -r .accessToken)
curl -s $G/api/analytics/dashboard -H "Authorization: Bearer $T" | jq                                           # 200
curl -s -o /dev/null -w "%{http_code}\n" $G/api/analytics/dashboard -H "$A"                                   # 403 (STUDENT)
```

## 4. Cas d'erreur attendus
| Requête | Code |
|---|---|
| `GET $G/api/profiles/$PID` sans jeton | 401 |
| `POST /api/profiles` même compte deux fois | 409 |
| `POST /api/profiles/{id}/subjects` avec `"type":"X"` | 400 |
| `POST /api/profiles/{id}/availabilities` fin < début ou jour invalide | 400 |
| `GET /api/profiles/999999` ou `/999999/reputation` | 404 |
| `GET /api/profiles/tutors` sans `courseId` | 400 |
| `curl -H 'X-User-Role: ADMIN' $G/api/analytics/dashboard` (en-tête forgé, sans jeton) | 401 (la gateway supprime les `X-User-*` sans Bearer) |
| MS1 : email déjà pris / compte désactivé / non-ADMIN sur `/accounts` | 409 / 403 / 403 |

Note : les comptes du seed MS1 (`student1@peerlearn.tn`…) sont insérés **sans** événement ; ils n'ont donc pas de profil MS2
(créez-le avec `POST /api/profiles`). Utilisez `/api/auth/register` pour tester le flux événementiel.

## 5. Keycloak
- Console : http://localhost:8180 (identifiants `KEYCLOAK_ADMIN*` dans `docker-compose.yml`), realm **peerlearn**.
- Le realm (rôles STUDENT, TEACHER, ADMIN et client `peerlearn-app`) est importé depuis `keycloak/peerlearn-realm.json` au premier démarrage.
- `POST /api/auth/login` renvoie un jeton signé par Keycloak (RS256). La gateway **et chaque service** vérifient sa signature, son émetteur et sa date.
- En mode Keycloak, les en-têtes `X-User-*` ne sont plus acceptés à la place d'un jeton, même en appelant un service directement.
- Un compte créé avant Keycloak, ou un compte du seed, est ajouté à Keycloak à sa première connexion. Il n'apparaît donc pas dans la console avant.
- Sans Docker, `AUTH_KEYCLOAK_ENABLED` vaut `false` : MS1 signe lui-même des jetons HS256.

## 6. MS7 forum-chat
Endpoints, règles et chat : voir `ms7-forum-chat/README.md`. Une question créée doit apparaître dans MS6 (queue `analytics.post-created`).

## 7. Arrêt
`docker compose down` (ajouter `-v` pour effacer MySQL).
