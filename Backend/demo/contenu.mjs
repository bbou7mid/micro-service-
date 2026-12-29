// Contenu de demonstration : modules, cours, ressources, quiz et forum.
// Quiz : [question, bonne reponse, autre choix, autre choix, ...]. L'ordre des choix est change par remplir.mjs.

export const MODULES = [
  ['Programmation', '3e année'],
  ['Mathématiques', '3e année'],
  ['Bases de données', '3e année'],
  ['Développement web', '4e année'],
  ['Architecture distribuée', '4e année'],
  ['Outils et sécurité', '4e année'],
]

export const COURSES = [
  {
    module: 'Programmation', title: 'Introduction à Java',
    description: `Les bases du langage Java pour bien commencer.

Au programme :
• variables, types et opérateurs ;
• conditions et boucles ;
• méthodes et tableaux ;
• premiers objets et chaînes de caractères.

Aucun prérequis : il suffit d'avoir un ordinateur et l'envie d'essayer.`,
    resources: [
      ['Apprendre Java pas à pas', 'Lien', 'https://dev.java/learn/'],
      ['Les bases du langage (Oracle)', 'Lien', 'https://docs.oracle.com/javase/tutorial/java/nutsandbolts/index.html'],
      ['Exercices Java corrigés', 'Exercice', 'https://exercism.org/tracks/java'],
    ],
  },
  {
    module: 'Mathématiques', title: 'Statistiques et probabilités',
    description: `Comprendre et résumer un ensemble de données.

Au programme :
• moyenne, médiane et mode ;
• variance et écart-type ;
• loi normale ;
• probabilités et événements indépendants.

Utile pour l'analyse de données et l'intelligence artificielle.`,
    resources: [
      ['Statistique descriptive', 'Lien', 'https://fr.wikipedia.org/wiki/Statistique_descriptive'],
      ['Loi normale expliquée', 'Lien', 'https://fr.wikipedia.org/wiki/Loi_normale'],
    ],
  },
  {
    module: 'Bases de données', title: 'Bases de données et SQL',
    description: `Créer une base relationnelle et l'interroger avec SQL.

Au programme :
• tables, clés primaires et clés étrangères ;
• SELECT, WHERE et ORDER BY ;
• jointures ;
• GROUP BY et fonctions de calcul.

Chaque notion est suivie d'un exercice à faire en ligne.`,
    resources: [
      ['Cours SQL en français', 'Lien', 'https://sql.sh/'],
      ['Exercices SQL interactifs', 'Exercice', 'https://sqlbolt.com/'],
      ['Tutoriel MySQL', 'Lien', 'https://dev.mysql.com/doc/refman/8.0/en/tutorial.html'],
    ],
  },
  {
    module: 'Programmation', title: 'Java orienté objet (POO)',
    description: `Organiser un programme avec des classes et des objets.

Au programme :
• classes, objets et constructeurs ;
• encapsulation ;
• héritage et polymorphisme ;
• interfaces et classes abstraites.

À suivre après « Introduction à Java ».`,
    resources: [
      ['Tutoriel Java', 'Lien', 'https://docs.oracle.com/javase/tutorial/'],
      ['Les concepts de la POO (Oracle)', 'Lien', 'https://docs.oracle.com/javase/tutorial/java/concepts/index.html'],
    ],
  },
  {
    module: 'Bases de données', title: 'MongoDB et bases NoSQL',
    description: `Stocker des documents sans tables ni schéma fixe.

Au programme :
• documents et collections ;
• lire, ajouter et modifier des données ;
• index ;
• quand choisir NoSQL ou SQL.

Dans PeerLearn, le forum et le chat utilisent MongoDB.`,
    resources: [
      ['Introduction à MongoDB', 'Lien', 'https://www.mongodb.com/docs/manual/introduction/'],
      ['Lire et modifier des données', 'Lien', 'https://www.mongodb.com/docs/manual/crud/'],
    ],
  },
  {
    module: 'Développement web', title: 'React : créer un site dynamique',
    description: `Construire une interface avec des composants.

Au programme :
• composants et props ;
• état avec useState ;
• effets avec useEffect ;
• listes, formulaires et appels à une API.

Le site de PeerLearn est écrit avec React.`,
    resources: [
      ['Apprendre React', 'Lien', 'https://fr.react.dev/learn'],
      ['Projet guidé : le morpion', 'Exercice', 'https://fr.react.dev/learn/tutorial-tic-tac-toe'],
    ],
  },
  {
    module: 'Développement web', title: 'API REST avec Spring Boot',
    description: `Créer une API propre et la documenter.

Au programme :
• méthodes GET, POST, PUT et DELETE ;
• codes de réponse HTTP ;
• contrôleur, service et repository ;
• validation des données et Swagger.`,
    resources: [
      ['Créer un service REST', 'Exercice', 'https://spring.io/guides/gs/rest-service'],
      ['Les codes de réponse HTTP', 'Lien', 'https://developer.mozilla.org/fr/docs/Web/HTTP/Reference/Status'],
    ],
  },
  {
    module: 'Architecture distribuée', title: 'Microservices avec Spring Cloud',
    description: `Découper une application en petits services indépendants.

Au programme :
• registre de services avec Eureka ;
• API Gateway et répartition de charge ;
• configuration centralisée ;
• appels OpenFeign et messages RabbitMQ.

PeerLearn est construit avec cette architecture.`,
    resources: [
      ['Spring Cloud', 'Lien', 'https://spring.io/projects/spring-cloud'],
      ['Comprendre les microservices', 'Lien', 'https://microservices.io/patterns/microservices.html'],
      ['Tutoriels RabbitMQ', 'Exercice', 'https://www.rabbitmq.com/tutorials'],
    ],
  },
  {
    module: 'Architecture distribuée', title: 'Docker et conteneurs',
    description: `Lancer une application de la même façon sur tous les ordinateurs.

Au programme :
• images et conteneurs ;
• écrire un Dockerfile ;
• volumes et réseaux ;
• lancer plusieurs services avec Docker Compose.`,
    resources: [
      ['Premiers pas avec Docker', 'Lien', 'https://docs.docker.com/get-started/'],
      ['Docker Compose', 'Lien', 'https://docs.docker.com/compose/'],
    ],
  },
  {
    module: 'Outils et sécurité', title: 'Sécurité web : JWT et Keycloak',
    description: `Protéger une application et ses utilisateurs.

Au programme :
• différence entre authentification et autorisation ;
• jetons JWT et signature ;
• OAuth 2.0 et OpenID Connect avec Keycloak ;
• les attaques les plus fréquentes.`,
    resources: [
      ['Les 10 risques les plus courants (OWASP)', 'Lien', 'https://owasp.org/www-project-top-ten/'],
      ['Comprendre les jetons JWT', 'Lien', 'https://jwt.io/introduction'],
      ['Documentation de Keycloak', 'Lien', 'https://www.keycloak.org/documentation'],
    ],
  },
  {
    module: 'Outils et sécurité', title: 'Git et GitHub',
    description: `Travailler à plusieurs sans perdre son code.

Au programme :
• commit, push et pull ;
• branches et fusion ;
• résoudre un conflit ;
• pull requests et tests automatiques.`,
    resources: [
      ['Le livre Pro Git en français', 'Lien', 'https://git-scm.com/book/fr/v2'],
      ['Apprendre les branches en jouant', 'Exercice', 'https://learngitbranching.js.org/?locale=fr_FR'],
    ],
  },
  {
    by: 'hatem', module: 'Programmation', title: 'Algorithmique et structures de données',
    description: `Écrire des programmes rapides et choisir la bonne structure.

Au programme :
• mesurer la complexité d'un algorithme ;
• listes, piles et files ;
• recherche et tri ;
• arbres et tables de hachage.

À suivre après « Introduction à Java ».`,
    resources: [
      ['Voir les algorithmes en images', 'Lien', 'https://visualgo.net/en'],
      ['Structures de données pas à pas', 'Exercice', 'https://www.w3schools.com/dsa/'],
    ],
  },
  {
    by: 'leila', module: 'Programmation', title: "Python pour l'analyse de données",
    description: `Lire, nettoyer et résumer des données avec Python.

Au programme :
• listes, dictionnaires et fonctions ;
• tableaux avec pandas ;
• valeurs manquantes ;
• premiers graphiques.

Les exercices utilisent de petits fichiers fournis dans le cours.`,
    resources: [
      ['Le tutoriel Python en français', 'Lien', 'https://docs.python.org/fr/3/tutorial/'],
      ['pandas en 10 minutes', 'Lien', 'https://pandas.pydata.org/docs/user_guide/10min.html'],
      ['Exercices pandas', 'Exercice', 'https://www.kaggle.com/learn/pandas'],
    ],
  },
  {
    by: 'leila', module: 'Mathématiques', title: 'Algèbre linéaire',
    description: `Les vecteurs et les matrices, expliqués par l'image.

Au programme :
• vecteurs et opérations ;
• matrices et produit matriciel ;
• systèmes d'équations ;
• déterminant et matrice inverse.

Une base utile pour l'image, la 3D et l'intelligence artificielle.`,
    resources: [
      ["L'essentiel en animations", 'Lien', 'https://www.3blue1brown.com/topics/linear-algebra'],
      ['Exercices progressifs', 'Exercice', 'https://www.khanacademy.org/math/linear-algebra'],
      ["Vue d'ensemble", 'Lien', 'https://fr.wikipedia.org/wiki/Alg%C3%A8bre_lin%C3%A9aire'],
    ],
  },
  {
    by: 'hatem', module: 'Outils et sécurité', title: 'Linux et ligne de commande',
    description: `Être à l'aise dans un terminal.

Au programme :
• se déplacer et gérer des fichiers ;
• droits et utilisateurs ;
• chercher dans un texte avec grep ;
• écrire un petit script.

Ces commandes servent aussi dans les conteneurs Docker.`,
    resources: [
      ['La ligne de commande pour débuter', 'Lien', 'https://ubuntu.com/tutorials/command-line-for-beginners'],
      ['Apprendre en jouant : Bandit', 'Exercice', 'https://overthewire.org/wargames/bandit/'],
    ],
  },
  {
    by: 'hatem', module: 'Outils et sécurité', title: 'Tests et qualité du code',
    description: `Modifier son code sans peur de le casser.

Au programme :
• tests unitaires avec JUnit ;
• tests d'une API Spring Boot ;
• remplacer un service avec un mock ;
• lancer les tests à chaque envoi sur GitHub.`,
    resources: [
      ['Guide de JUnit 5', 'Lien', 'https://junit.org/junit5/docs/current/user-guide/'],
      ['Tester une application Spring', 'Exercice', 'https://spring.io/guides/gs/testing-web'],
      ['La pyramide des tests', 'Lien', 'https://martinfowler.com/articles/practical-test-pyramid.html'],
    ],
  },
]

export const QUIZZES = [
  {
    course: 'Java orienté objet (POO)', title: 'Les bases de la POO', difficulty: 'EASY', durationMin: 10,
    questions: [
      ["Quel mot-clé permet à une classe d'hériter d'une autre ?", 'extends', 'implements', 'inherits', 'super'],
      ['Comment protéger un attribut pour qu\'il soit lisible seulement dans sa classe ?', 'private', 'public', 'static', 'final'],
      ['À quoi sert un constructeur ?', 'À initialiser un nouvel objet', 'À supprimer un objet', 'À copier une classe', 'À afficher un objet'],
      ["Combien de classes une classe Java peut-elle étendre directement ?", 'Une seule', 'Deux', 'Autant que voulu', 'Aucune'],
      ["Que permet l'annotation @Override ?", "De vérifier qu'une méthode redéfinit celle de la classe parente", 'De rendre une méthode privée', 'De créer une interface', "D'accélérer la méthode"],
    ],
  },
  {
    course: 'Bases de données et SQL', title: 'SQL : jointures et calculs', difficulty: 'MEDIUM', durationMin: 12,
    questions: [
      ['Quelle jointure garde seulement les lignes présentes dans les deux tables ?', 'INNER JOIN', 'LEFT JOIN', 'RIGHT JOIN', 'CROSS JOIN'],
      ['Quelle clause filtre les groupes après un GROUP BY ?', 'HAVING', 'WHERE', 'ORDER BY', 'LIMIT'],
      ['Que compte COUNT(*) ?', 'Toutes les lignes', 'Les valeurs différentes', 'Les colonnes', 'Les valeurs NULL seulement'],
      ['À quoi sert une clé étrangère ?', "À relier une ligne à la clé d'une autre table", 'À chiffrer une colonne', 'À trier une table', 'À supprimer les doublons'],
      ['Comment tester une valeur absente ?', 'colonne IS NULL', 'colonne = NULL', "colonne = ''", 'colonne == NULL'],
    ],
  },
  {
    course: 'MongoDB et bases NoSQL', title: 'Découvrir MongoDB', difficulty: 'EASY', durationMin: 10,
    questions: [
      ['Comment MongoDB stocke-t-il une donnée ?', 'Dans un document', 'Dans une ligne de table', 'Dans un fichier Excel', 'Dans un tableau à deux dimensions'],
      ['Quel est l\'équivalent d\'une table SQL dans MongoDB ?', 'Une collection', 'Un index', 'Un cluster', 'Un champ'],
      ['Quel champ identifie chaque document ?', '_id', 'key', 'primary', 'uuid'],
      ['À quoi sert un index ?', 'À accélérer les recherches', 'À compresser les images', 'À créer un mot de passe', 'À dupliquer la base'],
      ['Quelle commande ajoute un seul document ?', 'insertOne()', 'addRow()', 'findOne()', 'createTable()'],
    ],
  },
  {
    course: 'React : créer un site dynamique', title: 'React : composants et état', difficulty: 'MEDIUM', durationMin: 12,
    questions: [
      ['Quel hook garde une valeur qui change dans un composant ?', 'useState', 'useRoute', 'useClass', 'usePage'],
      ['Comment un parent donne-t-il une valeur à son enfant ?', 'Avec les props', 'Avec un cookie', 'Avec une feuille CSS', 'Avec un fichier .env'],
      ["Pourquoi donner une « key » aux éléments d'une liste ?", 'Pour que React reconnaisse chaque élément', 'Pour chiffrer la liste', 'Pour trier la liste', 'Pour la rendre cliquable'],
      ['Que se passe-t-il quand un état change ?', "React affiche de nouveau le composant", 'La page entière se recharge', 'Le navigateur se ferme', "Rien, il faut recharger la page"],
      ['Quel hook sert à lancer un effet, par exemple une connexion ?', 'useEffect', 'useStyle', 'useHTML', 'useServer'],
    ],
  },
  {
    course: 'API REST avec Spring Boot', title: 'Méthodes et codes HTTP', difficulty: 'EASY', durationMin: 10,
    questions: [
      ['Quelle méthode HTTP sert à lire une donnée ?', 'GET', 'POST', 'DELETE', 'PATCH'],
      ['Quel code indique une création réussie ?', '201', '200', '404', '500'],
      ["Quel code signifie « vous n'êtes pas connecté » ?", '401', '403', '404', '409'],
      ["Quel code signifie « vous n'avez pas le droit » ?", '403', '401', '201', '503'],
      ['Quelle annotation déclare un contrôleur REST ?', '@RestController', '@Entity', '@Repository', '@Bean'],
    ],
  },
  {
    course: 'Microservices avec Spring Cloud', title: 'Architecture microservices', difficulty: 'MEDIUM', durationMin: 12,
    questions: [
      ["Quel est le rôle d'Eureka ?", 'Tenir la liste des services et de leurs adresses', 'Stocker les mots de passe', 'Dessiner les pages', 'Compiler le code'],
      ["À quoi sert l'API Gateway ?", "À donner une seule entrée à tous les services", 'À sauvegarder les bases', 'À écrire les tests', 'À remplacer Docker'],
      ['Quelle bibliothèque facilite les appels directs entre services ?', 'OpenFeign', 'JUnit', 'Hibernate', 'Lombok'],
      ['Pourquoi envoyer un message avec RabbitMQ ?', "Pour ne pas attendre la réponse de l'autre service", 'Pour afficher une image', 'Pour créer une table', 'Pour changer de langage'],
      ['Que fait la répartition de charge ?', 'Elle partage les demandes entre plusieurs exemplaires', 'Elle réduit la taille du code', 'Elle supprime les erreurs 404', 'Elle chiffre les messages'],
    ],
  },
  {
    course: 'Microservices avec Spring Cloud', title: 'Pannes et communication entre services', difficulty: 'HARD', durationMin: 15,
    questions: [
      ["Que fait un disjoncteur (circuit breaker) ?", "Il arrête d'appeler un service en panne pendant un moment", 'Il éteint le serveur', 'Il supprime la base', 'Il double les demandes'],
      ['RabbitMQ est arrêté. Comment ne pas perdre un événement ?', "Le garder en base et l'envoyer plus tard", "L'ignorer", "L'afficher dans la console", "Redémarrer le navigateur"],
      ['Pourquoi un service doit-il ignorer les messages reçus en double ?', 'Un message peut être envoyé deux fois après une panne', 'Pour économiser du papier', 'Parce que RabbitMQ change les messages', "Parce qu'Eureka les supprime"],
      ['Quel code HTTP indique un service momentanément indisponible ?', '503', '404', '201', '302'],
      ['Pourquoi donner une base à chaque microservice ?', "Pour qu'il puisse évoluer sans casser les autres", 'Pour utiliser plus de disque', 'Pour éviter les tests', 'Parce que MySQL accepte une seule table'],
    ],
  },
  {
    course: 'Docker et conteneurs', title: 'Docker : les notions clés', difficulty: 'EASY', durationMin: 10,
    questions: [
      ['Quelle est la différence entre une image et un conteneur ?', "Le conteneur est une image en cours d'exécution", "L'image est toujours une photo", 'Il n\'y en a aucune', 'Le conteneur sert à créer Windows'],
      ['Quel fichier décrit la construction d\'une image ?', 'Dockerfile', 'pom.xml', 'package.json', 'README.md'],
      ['Quelle commande démarre tous les services d\'un fichier Compose ?', 'docker compose up', 'docker start all', 'docker run compose', 'docker build up'],
      ['À quoi sert un volume ?', 'À garder les données quand le conteneur est supprimé', 'À augmenter le son', 'À accélérer Internet', 'À changer de port'],
      ['Que signifie "8080:80" dans les ports ?', 'Le port 8080 du PC mène au port 80 du conteneur', 'Le port 80 du PC mène au port 8080 du conteneur', 'Les deux ports sont fermés', 'Il y a 8080 conteneurs'],
    ],
  },
  {
    course: 'Sécurité web : JWT et Keycloak', title: 'Jetons JWT et connexion', difficulty: 'HARD', durationMin: 15,
    questions: [
      ["Combien de parties a un jeton JWT signé ?", 'Trois', 'Une', 'Deux', 'Cinq'],
      ['Que garantit la signature d\'un jeton ?', "Qu'il n'a pas été modifié", 'Que son contenu est secret', "Qu'il n'expire jamais", 'Que l\'utilisateur est administrateur'],
      ['Peut-on lire le contenu d\'un JWT sans la clé ?', "Oui, il est encodé mais pas chiffré", 'Non, jamais', 'Seulement avec Keycloak', 'Seulement après son expiration'],
      ['Que signifie autorisation ?', "Vérifier ce qu'un utilisateur a le droit de faire", "Vérifier l'identité d'un utilisateur", 'Créer un mot de passe', 'Fermer la session'],
      ['À quoi sert PKCE dans la connexion ?', "À empêcher l'utilisation d'un code volé", 'À accélérer la page', 'À stocker les photos', 'À traduire le site'],
    ],
  },
  {
    course: 'Git et GitHub', title: 'Git au quotidien', difficulty: 'EASY', durationMin: 10,
    questions: [
      ['Quelle commande envoie vos commits sur GitHub ?', 'git push', 'git pull', 'git add', 'git status'],
      ['Quelle commande récupère le travail des autres ?', 'git pull', 'git push', 'git init', 'git commit'],
      ['À quoi sert une branche ?', 'À travailler sans toucher la version principale', 'À supprimer le projet', 'À changer de mot de passe', 'À compresser les fichiers'],
      ["Quand un conflit apparaît-il ?", 'Quand deux personnes ont changé les mêmes lignes', 'Quand Internet est lent', 'À chaque commit', 'Quand le fichier est vide'],
      ['Que faut-il écrire dans un message de commit ?', 'Une phrase courte qui décrit le changement', 'Son mot de passe', 'Tout le code', 'Rien'],
    ],
  },
  {
    by: 'hatem', course: 'Algorithmique et structures de données', title: 'Complexité et structures de données', difficulty: 'MEDIUM', durationMin: 12,
    questions: [
      ['Quelle est la complexité de la recherche dichotomique dans un tableau trié ?', 'O(log n)', 'O(n)', 'O(n²)', 'O(1)'],
      ['Quelle structure suit la règle « dernier entré, premier sorti » ?', 'La pile', 'La file', "L'arbre", 'La table de hachage'],
      ['Quelle condition faut-il pour la recherche dichotomique ?', 'Le tableau doit être trié', 'Le tableau doit être vide', 'Les valeurs doivent être des textes', 'Le tableau doit avoir une taille paire'],
      ['Deux boucles imbriquées sur n éléments donnent en général :', 'O(n²)', 'O(n)', 'O(log n)', 'O(2)'],
      ['En moyenne, combien de temps prend une recherche dans une table de hachage ?', 'O(1)', 'O(n)', 'O(n²)', 'O(n log n)'],
    ],
  },
  {
    by: 'leila', course: "Python pour l'analyse de données", title: 'Python : listes et DataFrames', difficulty: 'EASY', durationMin: 10,
    questions: [
      ['Quel est le numéro du premier élément d\'une liste Python ?', '0', '1', '-1', "Il n'y en a pas"],
      ['Quelle fonction pandas lit un fichier CSV ?', 'read_csv()', 'open_csv()', 'load()', 'import_file()'],
      ["Que montre df.head() ?", 'Les premières lignes du tableau', 'Le nom du fichier', 'La dernière colonne', 'Les erreurs du programme'],
      ['Quelle structure associe une clé à une valeur ?', 'Le dictionnaire', 'La liste', 'Le tuple', "L'ensemble"],
      ['Quelle méthode supprime les lignes avec des valeurs manquantes ?', 'dropna()', 'fillna()', 'clear()', 'remove()'],
    ],
  },
  {
    by: 'leila', course: 'Algèbre linéaire', title: 'Vecteurs et matrices', difficulty: 'MEDIUM', durationMin: 15,
    questions: [
      ['Quelle est la somme des vecteurs (1, 2) et (3, 4) ?', '(4, 6)', '(3, 8)', '(4, 4)', '(2, 2)'],
      ['On multiplie une matrice 2×3 par une matrice 3×4. Quelle est la taille du résultat ?', '2×4', '3×3', '4×2', 'Le calcul est impossible'],
      ['Quel est le déterminant de la matrice [[1, 2], [3, 4]] ?', '-2', '10', '2', '0'],
      ['Que vaut le produit scalaire de deux vecteurs perpendiculaires ?', '0', '1', '-1', 'Leur longueur'],
      ['Quand une matrice carrée a-t-elle une inverse ?', 'Quand son déterminant est différent de 0', 'Toujours', 'Quand elle contient un 0', 'Quand son déterminant vaut 0'],
    ],
  },
  {
    by: 'hatem', course: 'Linux et ligne de commande', title: 'Commandes Linux essentielles', difficulty: 'EASY', durationMin: 10,
    questions: [
      ['Quelle commande affiche les fichiers du dossier ?', 'ls', 'cd', 'rm', 'pwd'],
      ['Quelle commande affiche le dossier où vous êtes ?', 'pwd', 'ls', 'who', 'cat'],
      ['Comment rendre un script exécutable ?', 'chmod +x script.sh', 'chown script.sh', 'run script.sh', 'mkdir script.sh'],
      ['Quelle commande cherche un mot dans un fichier ?', 'grep', 'touch', 'mv', 'echo'],
      ['À quoi sert le symbole | (pipe) ?', "À envoyer le résultat d'une commande à la suivante", 'À séparer deux dossiers', 'À supprimer un fichier', 'À écrire un commentaire'],
    ],
  },
  {
    by: 'hatem', course: 'Tests et qualité du code', title: 'Tests automatiques : les bases', difficulty: 'MEDIUM', durationMin: 12,
    questions: [
      ["Que vérifie un test unitaire ?", 'Une petite partie du code, seule', "Toute l'application avec la base", 'La vitesse du réseau', 'Les couleurs du site'],
      ['Quelle annotation JUnit 5 déclare un test ?', '@Test', '@Check', '@Run', '@Bean'],
      ['À quoi sert un mock ?', 'À remplacer un service réel pendant le test', 'À supprimer les tests lents', 'À compiler plus vite', 'À créer une base de données'],
      ['Quand lancer les tests automatiques ?', 'À chaque envoi du code', 'Une fois par an', 'Seulement après un problème', 'Jamais sur un petit projet'],
      ['Que faire en premier quand on trouve un bug ?', 'Écrire un test qui le montre', 'Supprimer la fonction', 'Désactiver les tests', "Attendre qu'il disparaisse"],
    ],
  },
  {
    by: 'leila', course: 'Statistiques et probabilités', title: 'Probabilités : premiers calculs', difficulty: 'HARD', durationMin: 15,
    questions: [
      ['On lance un dé équilibré. Quelle est la probabilité d\'obtenir un nombre pair ?', '1/2', '1/6', '1/3', '2/3'],
      ['On lance deux pièces. Quelle est la probabilité d\'obtenir deux fois pile ?', '1/4', '1/2', '1/3', '3/4'],
      ['A et B sont indépendants. Que vaut P(A et B) ?', 'P(A) × P(B)', 'P(A) + P(B)', 'P(A) − P(B)', '1'],
      ["La probabilité d'un événement est 0,3. Quelle est celle de son contraire ?", '0,7', '0,3', '1,3', '0'],
      ["Dans une loi normale, quelle part des valeurs est à moins d'un écart-type de la moyenne ?", 'Environ 68 %', 'Environ 50 %', 'Environ 95 %', '100 %'],
    ],
  },
  {
    by: 'hatem', course: 'Introduction à Java', title: 'Java : boucles et tableaux', difficulty: 'EASY', durationMin: 10,
    questions: [
      ['Combien de fois tourne for (int i = 0; i < 5; i++) ?', '5 fois', '4 fois', '6 fois', 'Sans fin'],
      ["Comment connaître la taille d'un tableau t ?", 't.length', 't.size()', 't.count', 'length(t)'],
      ["Quel est l'indice du dernier élément d'un tableau de 10 cases ?", '9', '10', '1', '0'],
      ['Quelle boucle exécute son contenu au moins une fois ?', 'do ... while', 'while', 'for', 'for-each'],
      ['Que fait le mot-clé break dans une boucle ?', 'Il arrête la boucle', 'Il passe au tour suivant', 'Il ferme le programme', 'Il recommence la boucle'],
    ],
  },
]

export const FORUM = [
  {
    who: 'student2', course: 'Java orienté objet (POO)', title: 'Interface ou classe abstraite : comment choisir ?',
    content: "Les deux permettent de déclarer des méthodes sans les écrire. Dans quel cas faut-il utiliser l'une ou l'autre ?",
    answers: [
      ['teacher', "Utilisez une interface pour décrire ce qu'un objet sait faire, et une classe abstraite pour partager du code entre des classes proches. Une classe peut implémenter plusieurs interfaces, mais étendre une seule classe.", true],
      ['student1', "Exemple : Volant est une interface (oiseau, avion), Animal est une classe abstraite (chien, chat)."],
    ],
  },
  {
    who: 'student1', course: 'Docker et conteneurs', title: 'Mes données disparaissent quand je supprime le conteneur',
    content: "Je lance MySQL avec Docker. Quand je supprime le conteneur puis que je le recrée, ma base est vide. Est-ce normal ?",
    answers: [
      ['student2', "Oui, c'est normal. Ajoutez un volume sur /var/lib/mysql : les données restent alors sur votre ordinateur.", true],
    ],
  },
  {
    who: 'student1', course: 'Microservices avec Spring Cloud', title: 'Quand utiliser RabbitMQ plutôt que OpenFeign ?',
    content: "Les deux servent à faire communiquer des services. Comment savoir lequel choisir ?",
    answers: [
      ['teacher', "Si vous avez besoin de la réponse tout de suite, utilisez OpenFeign. Si vous voulez seulement prévenir un autre service, envoyez un message avec RabbitMQ."],
    ],
  },
]
