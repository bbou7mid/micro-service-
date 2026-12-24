# PeerLearn - MS3 Course Resource

## Description

Microservice de gestion des modules, des cours et des
ressources pédagogiques de la plateforme PeerLearn.

## Technologies utilisées

- Java 17
- Spring Boot 4.2.0
- Spring Data JPA
- MySQL / XAMPP
- Maven
- Swagger / OpenAPI
- RabbitMQ
- OpenFeign
- Eureka Discovery
- Spring Cloud Config
- Spring Security
- Keycloak
- Git

## Fonctionnalités

- Gestion des modules
- Gestion des cours
- Gestion des ressources pédagogiques
- Recherche des cours par mot-clé
- Pagination des résultats
- Incrémentation automatique du nombre de vues
- Classement des cours populaires
- Vérification de l'existence d'un cours
- Publication de l'événement CourseCreated
- Gestion des exceptions et validation des données
- Sécurisation des API par rôles

## Base de données

Nom : peerlearn_course_db

Tables :
- modules
- courses
- resources

Relations :
- Module 1 --- N Course
- Course 1 --- N Resource

## Démarrage en local

1. Démarrer MySQL avec XAMPP.
2. Créer la base peerlearn_course_db.
3. Exécuter la commande :

   mvn spring-boot:run

Port : 8083

## Swagger

http://localhost:8083/swagger-ui/index.html

## API REST

### Modules

| Méthode | Endpoint |
|---|---|
| POST | /api/modules |
| GET | /api/modules |
| GET | /api/modules/{id} |
| GET | /api/modules/{id}/courses |
| PUT | /api/modules/{id} |
| DELETE | /api/modules/{id} |

### Cours

| Méthode | Endpoint |
|---|---|
| POST | /api/courses |
| GET | /api/courses |
| GET | /api/courses/{id} |
| GET | /api/courses/popular |
| GET | /api/courses/{id}/exists |
| PUT | /api/courses/{id} |
| DELETE | /api/courses/{id} |

### Ressources

| Méthode | Endpoint |
|---|---|
| POST | /api/courses/{id}/resources |
| GET | /api/courses/{id}/resources |
| GET | /api/resources/{id} |
| PUT | /api/resources/{id} |
| DELETE | /api/resources/{id} |

## Communication asynchrone

RabbitMQ :
- Exchange : peerlearn.events
- Routing key : CourseCreated
- Event : CourseCreated
- Consommateurs prévus : MS4, MS5 et MS7

## Communication synchrone

API disponible pour les clients OpenFeign :

GET /api/courses/{id}/exists

## Sécurité

Authentification JWT avec Keycloak.

Rôles :
- STUDENT
- TEACHER
- ADMIN

## Profil d'intégration

Le profil integration active Eureka, Config Server,
RabbitMQ et la sécurité Keycloak.

Commande PowerShell :

    mvn spring-boot:run "-Dspring-boot.run.profiles=integration"

Les serveurs externes doivent être disponibles.

## État du projet

- Fonctionnalités principales développées.
- Compilation réussie.
- Principales API testées avec Swagger.
- Configurations d'intégration préparées.
- Tests d'intégration avec les autres microservices à réaliser.

## Projet académique

PeerLearn - ESPRIT
MS3 Course Resource
