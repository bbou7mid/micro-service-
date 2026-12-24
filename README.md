# PeerLearn

Plateforme de tutorat entre étudiants, en microservices. Mini-projet ESPRIT MT-41, 2026-2027.

## Architecture

```
Site React (:5173) ──> API Gateway (:8080) ──> MS1 … MS7
                        │                        ├─ OpenFeign : appels directs
Keycloak (:8180) ───────┤ jetons JWT             └─ RabbitMQ  : événements (peerlearn.events)
Eureka (:8761) ─────────┘ registre
```

| Service | Port | Rôle | Base | Responsable |
|---|---|---|---|---|
| ms1-auth | 8081 | Comptes, rôles, connexion | MySQL | Malek Nasri |
| ms2-profile | 8082 | Profils, disponibilités, notes | H2 | Nour Elhouda Charni |
| ms3-course-resource | 8083 | Modules, cours, ressources | MySQL | Zaineb Ben Ayed |
| ms4-tutoring | 8084 (interne) | Demandes, séances, évaluations | MySQL | Mohamed Koussay Elkar |
| ms5-assessment | 8085 | Quiz, correction automatique, scores | MySQL (XAMPP) | Ahmed Mokhtar |
| ms6-analytics | 8086 | Statistiques, classement, rapport | MySQL | Oussema Matmati |
| ms7-forum-chat | 8087 | Forum, votes, modération, chat | MongoDB | Commun |

Technologies : Java 17, Spring Boot 3, Spring Cloud (Gateway, Eureka, OpenFeign), Keycloak 25, RabbitMQ, MySQL, H2, MongoDB, Docker Compose, React 19 + Vite.

## Événements RabbitMQ

| Événement | Envoyé par | Reçu par |
|---|---|---|
| AccountRegistered | MS1 | MS2 |
| CourseCreated | MS3 | MS5, MS7 |
| SessionCompleted | MS4 | MS6 |
| SessionRated | MS4 | MS2, MS6 |
| QuizSubmitted | MS5 | MS6 |
| PostCreated | MS7 | MS6 |

## Lancer le projet

À installer : Docker Desktop, Node.js 22 ou plus, XAMPP (MySQL sur le port 3306, utilisateur `root` sans mot de passe, pour MS5).

1. Démarrer Docker Desktop, puis **MySQL** dans XAMPP.
2. Depuis la racine du dépôt :
   ```
   cd Backend
   docker compose up -d --build
   ```
   Le premier lancement télécharge les images : il peut être long.
3. Vérifier que tous les services sont dans Eureka : http://localhost:8761
4. Démarrer le site, depuis la racine du dépôt :
   ```
   cd Frontend
   npm install
   npm run dev
   ```
5. Ouvrir http://localhost:5173

Les comptes de démonstration (administrateur, enseignant, étudiants) sont créés par `Backend/ms1-auth/src/main/java/com/peerlearn/auth/service/DevSeedService.java`.
Une inscription crée un compte STUDENT ou TEACHER ; seul un administrateur peut donner le rôle ADMIN.

## Pages du site

| Page | Service | Qui |
|---|---|---|
| Cours (cours, ressources, modules) | MS3 | Tous ; ajout et modification : enseignant, administrateur ; suppression : administrateur |
| Quiz | MS5 | Tous |
| Tutorat (demande, séances, note) | MS4 | Tous ; la demande est réservée aux étudiants |
| Profil et tuteurs | MS2 | Tous |
| Forum et chat | MS7 | Tous |
| Statistiques | MS6 | Progression : étudiant ; tableau de bord : enseignant, administrateur |
| Comptes | MS1 | Administrateur |

## Adresses utiles

| Quoi | Adresse |
|---|---|
| Swagger d'un service | `http://localhost:<port>/swagger-ui.html` |
| Keycloak (realm `peerlearn`) | http://localhost:8180 |
| Eureka | http://localhost:8761 |
| RabbitMQ | http://localhost:15672 |

## Sécurité

MS1 connecte l'utilisateur auprès de Keycloak et renvoie un jeton JWT. La passerelle et chaque service vérifient sa signature, puis le rôle (STUDENT, TEACHER, ADMIN).
Les mots de passe et secrets de ce dépôt servent au développement seulement.

## Tests

`mvn test` dans le dossier d'un service. MS3 a besoin d'un MySQL (`DB_URL`, `DB_USER`, `DB_PASSWORD`) et MS7 de Docker.
Scénarios complets : [TESTING.md](Backend/TESTING.md).
