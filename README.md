# PeerLearn

Plateforme de tutorat entre étudiants, en microservices. Mini-projet ESPRIT MT-41, 2026-2027.

## Architecture

```
Site React (:5173) ──> API Gateway (:8080) ──> MS1 … MS9
                        │                        ├─ OpenFeign : appels directs
Keycloak (:8180) ───────┤ jetons JWT             └─ RabbitMQ  : événements (peerlearn.events)
Eureka (:8761) ─────────┤ registre
Config Server (:8888) ──┘ configuration (dossier Backend/config-repo)

Prometheus (:9090) ──> mesures ──> Grafana (:3001)
```

| Service | Port | Rôle | Base | Responsable |
|---|---|---|---|---|
| ms1-auth | 8081 | Comptes, rôles, connexion | MySQL | Malek Nasri |
| ms2-profile | 8082 | Profils, disponibilités, notes | MySQL | Nour Elhouda Charni |
| ms3-course-resource | 8083 | Modules, cours, ressources | MySQL | Zaineb Ben Ayed |
| ms4-tutoring | 8084 (interne) | Demandes, séances, évaluations | MySQL | Mohamed Koussay Elkar |
| ms5-assessment | 8085 | Quiz, correction automatique, scores | MySQL (XAMPP) | Ahmed Mokhtar |
| ms6-analytics | 8086 | Statistiques, classement, rapport | MySQL | Oussema Matmati |
| ms7-forum-node | 8087 | Forum, votes, modération, chat (**Node.js**) | MongoDB | Commun |
| ms8-ai | 8088 | Assistant IA (**Python**, Gemini) | aucune | Commun |
| ms9-notification | 8089 | Notifications (**Python**) | MongoDB | Commun |

Technologies : Java 17, Spring Boot 3, Node.js 22 (MS7), Python 3.13 (MS8 avec Gemini, MS9), Spring Cloud (Gateway, Eureka, OpenFeign), Keycloak 25, RabbitMQ, MySQL, MongoDB, Docker Compose, React 19 + Vite.

## Événements RabbitMQ

| Événement | Envoyé par | Reçu par |
|---|---|---|
| AccountRegistered | MS1 | MS2, MS9 |
| CourseCreated | MS3 | MS5, MS7, MS9 |
| SessionCompleted | MS4 | MS6, MS9 |
| SessionRated | MS4 | MS2, MS6, MS9 |
| QuizSubmitted | MS5 | MS6, MS9 |
| PostCreated | MS7 | MS6, MS9 |

## Notifications (MS9)

MS9 lit tous les événements du tableau dans sa propre file (`notification.events`) et les transforme en notifications : quiz corrigé (étudiant), séance terminée (étudiant et tuteur), nouvelle note (tuteur), nouveau cours (tous), nouvelle question (enseignants), nouveau compte (administrateur). Le site les montre avec la cloche. Un événement reçu deux fois ne crée qu'une notification ; elles sont gardées 90 jours. MS2 donne le profil de l'utilisateur et MS3 le titre des cours.

## Assistant IA (MS8)

Le bouton « Assistant » est sur toutes les pages. L'IA choisit elle-même les services à lire : résultats (MS5), cours (MS3), tuteurs (MS2 et MS4), forum (MS7) et, pour un administrateur, comptes sans e-mail (MS1). Elle ne fait que des lectures, avec le jeton de l'utilisateur.

Pour l'activer, créer une clé gratuite sur https://aistudio.google.com/apikey, la mettre dans `.env` (`GEMINI_API_KEY=`), puis `docker compose up -d ms8-ai`. Avec l'offre gratuite, Google peut utiliser les textes envoyés pour améliorer ses produits : ne pas y mettre de vraies données personnelles. Les limites par utilisateur sont dans `config-repo/ai.properties`. Sans clé, la réponse vient de règles simples et l'écran l'indique.

## Lancer le projet

À installer : Docker Desktop et XAMPP (MySQL sur le port 3306, utilisateur `root` sans mot de passe, pour MS5).

1. Démarrer Docker Desktop, puis **MySQL** dans XAMPP.
2. Depuis la racine du dépôt :
   ```
   cd Backend
   docker compose up -d --build
   ```
   Le premier lancement télécharge les images : il peut être long.
3. Vérifier que tous les services sont dans Eureka : http://localhost:8761
4. Ouvrir http://localhost:5173

**Ajouter les cours, les quiz, les étudiants et l'activité de démonstration** (Node.js 22, projet démarré), depuis `Backend` :
```
node demo/remplir.mjs
```
Les cours et les quiz sont dans `demo/contenu.mjs` ; les étudiants (personnes inventées), les séances, les résultats, le forum et le chat dans `demo/communaute.mjs`. `demo/dates.mjs` répartit les dates sur deux semaines. Relancer la commande n'ajoute rien en double.

**Sans XAMPP** (la base de MS5 est alors dans Docker), depuis `Backend` :
```
docker compose -f docker-compose.yml -f docker-compose.sans-xampp.yml up -d --build
```

**Pour modifier le site** : `docker stop peerlearn-frontend`, puis dans `Frontend` : `npm install` et `npm run dev` (Node.js 22 ou plus).

Les comptes de démonstration (administrateur, enseignant, étudiants) sont créés par `Backend/ms1-auth/src/main/java/com/peerlearn/auth/service/DevSeedService.java`.
Une inscription crée un compte STUDENT ou TEACHER ; seul un administrateur peut donner le rôle ADMIN.

## Pages du site

| Page | Service | Qui |
|---|---|---|
| Accueil (résumé, raccourcis) | tous les services | Tous |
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
| Swagger de tous les services | http://localhost:8080/swagger-ui.html |
| Swagger d'un seul service | `http://localhost:<port>/swagger-ui.html` |
| Configuration d'un service | http://localhost:8888/assessment/docker |
| Grafana (graphiques) | http://localhost:3001 |
| Prometheus | http://localhost:9090 |
| Keycloak (realm `peerlearn`) | http://localhost:8180 |
| Eureka | http://localhost:8761 |
| RabbitMQ | http://localhost:15672 |
| Mailpit (e-mails de test) | http://localhost:8026 |

## Mot de passe oublié (SMTP)

Sur la page de connexion, « Mot de passe oublié ? » envoie un code à 8 chiffres par e-mail. L'utilisateur l'écrit sur le site avec son nouveau mot de passe. MS1 crée le code (valable 15 minutes, 5 essais, une seule fois), l'envoie par SMTP, puis change le mot de passe dans sa base et dans Keycloak.

Par défaut, les e-mails arrivent dans Mailpit, une boîte mail de test : http://localhost:8026. Rien ne sort du PC.

Pour envoyer de vrais e-mails : dans `Backend`, copier `.env.example` sous le nom `.env`, le remplir, puis `docker compose up -d ms1-auth`. Ne pas mettre `.env` sur GitHub. L'e-mail ne contient aucun lien : le code se lit sur n'importe quel téléphone.

## Configuration centralisée

Le Config Server lit le dossier `Backend/config-repo` :
- `application.properties` : commun à tous les services branchés ;
- `application-docker.properties` : les adresses dans Docker ;
- `<nom du service>.properties` : les réglages d'un seul service.

La gateway et les 7 microservices sont branchés (`spring.config.import` en Java, `src/config.js` dans MS7). Si le Config Server est arrêté, ils démarrent avec leur propre fichier.

Après un changement dans `config-repo`, redémarrer le service concerné.

## Répartition de charge

MS5 tourne en 2 exemplaires (`ms5-assessment` et `ms5-assessment-2`), sur la même base. La gateway envoie les demandes à l'un puis à l'autre.
Elle vérifie toutes les 5 secondes que chacun est vivant. Si un exemplaire est arrêté, l'autre répond.

Pour le montrer : `docker stop peerlearn-ms5-assessment-2`, utiliser les quiz, puis `docker start peerlearn-ms5-assessment-2`. Le dernier graphique de Grafana montre les deux exemplaires.

## Surveillance

Prometheus lit `/actuator/prometheus` sur la gateway, Eureka, le Config Server et les 7 microservices. La gateway mesure aussi les requêtes et les temps de réponse des 7 microservices.

## Sécurité

Deux façons de se connecter : le formulaire du site (par MS1) ou la page de Keycloak, avec le thème PeerLearn (`keycloak-theme`, OpenID Connect et PKCE).

MS1 connecte l'utilisateur auprès de Keycloak et renvoie un jeton JWT. La passerelle et chaque service vérifient sa signature, puis le rôle (STUDENT, TEACHER, ADMIN).
Les mots de passe et secrets de ce dépôt servent au développement seulement.

## Tests

`mvn test` dans le dossier d'un service (`Backend/<service>`). MS3 et MS4 ont besoin d'un MySQL (`DB_URL`, `DB_USER`, `DB_PASSWORD`). Pour MS7 : `npm install` puis `npm test` dans `Backend/ms7-forum-node`, avec MongoDB démarré.
GitHub Actions (`.github/workflows/ci.yml`) lance les tests de chaque service et construit le site à chaque envoi.
Scénarios complets : [TESTING.md](Backend/TESTING.md).
