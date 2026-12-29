// Communaute de demonstration : personnes inventees, profils, tutorat, resultats, forum et chat.
// Dans ce fichier, "jour" compte par rapport a aujourd'hui : -3 = il y a 3 jours, 2 = dans 2 jours.

// Ces comptes sont crees par l'inscription normale, avec le mot de passe des etudiants de DevSeedService.java
export const ACCOUNTS = [
  { who: 'hatem', email: 'hatem.mansouri@peerlearn.tn', fullName: 'Prof. Hatem Mansouri', role: 'TEACHER' },
  { who: 'leila', email: 'leila.bouzid@peerlearn.tn', fullName: 'Prof. Leila Bouzid', role: 'TEACHER' },
  { who: 'ines', email: 'ines.mabrouk@peerlearn.tn', fullName: 'Inès Mabrouk', role: 'STUDENT' },
  { who: 'amine', email: 'amine.jlassi@peerlearn.tn', fullName: 'Amine Jlassi', role: 'STUDENT' },
  { who: 'sarra', email: 'sarra.hammami@peerlearn.tn', fullName: 'Sarra Hammami', role: 'STUDENT' },
  { who: 'youssef', email: 'youssef.chaabane@peerlearn.tn', fullName: 'Youssef Chaabane', role: 'STUDENT' },
  { who: 'nour', email: 'nour.khelifi@peerlearn.tn', fullName: 'Nour Khelifi', role: 'STUDENT' },
  { who: 'mehdi', email: 'mehdi.zouari@peerlearn.tn', fullName: 'Mehdi Zouari', role: 'STUDENT' },
  { who: 'rania', email: 'rania.ferchichi@peerlearn.tn', fullName: 'Rania Ferchichi', role: 'STUDENT' },
  { who: 'omar', email: 'omar.belhadj@peerlearn.tn', fullName: 'Omar Belhadj', role: 'STUDENT' },
]

const JAVA = 'Introduction à Java', POO = 'Java orienté objet (POO)', ALGO = 'Algorithmique et structures de données'
const PYTHON = "Python pour l'analyse de données", STATS = 'Statistiques et probabilités', ALGEBRE = 'Algèbre linéaire'
const SQL = 'Bases de données et SQL', MONGO = 'MongoDB et bases NoSQL', REACT = 'React : créer un site dynamique'
const REST = 'API REST avec Spring Boot', MICRO = 'Microservices avec Spring Cloud', DOCKER = 'Docker et conteneurs'
const SECU = 'Sécurité web : JWT et Keycloak', GIT = 'Git et GitHub', LINUX = 'Linux et ligne de commande'
const TESTS = 'Tests et qualité du code'

// help : cours ou la personne peut etre tuteur ; need : cours ou elle cherche de l'aide
export const PROFILES = [
  { who: 'student1', level: '3e année', help: [GIT, JAVA], need: [POO, DOCKER], slots: [['MONDAY', '16:00', '18:00'], ['WEDNESDAY', '14:00', '16:00']] },
  { who: 'student2', level: '4e année', help: [SQL, DOCKER, MICRO], need: [REACT], slots: [['THURSDAY', '10:00', '12:00'], ['SATURDAY', '09:00', '12:00']] },
  { who: 'ines', level: '4e année', help: [REACT, REST], need: [SECU], slots: [['TUESDAY', '14:00', '17:00'], ['FRIDAY', '10:00', '12:00']] },
  { who: 'amine', level: '3e année', help: [], need: [SQL, ALGO], slots: [['WEDNESDAY', '14:00', '17:00']] },
  { who: 'sarra', level: '4e année', help: [STATS, PYTHON, ALGEBRE], need: [MONGO], slots: [['MONDAY', '10:00', '12:00'], ['THURSDAY', '15:00', '18:00']] },
  { who: 'youssef', level: '3e année', help: [ALGO, JAVA], need: [STATS], slots: [['TUESDAY', '16:00', '18:00'], ['SATURDAY', '10:00', '12:00']] },
  { who: 'nour', level: '5e année', help: [SECU, LINUX], need: [], slots: [['WEDNESDAY', '17:00', '19:00']] },
  { who: 'mehdi', level: '4e année', help: [MONGO, REST, TESTS], need: [MICRO], slots: [['MONDAY', '14:00', '16:00'], ['FRIDAY', '14:00', '17:00']] },
  { who: 'rania', level: '3e année', help: [], need: [REACT, GIT, ALGEBRE], slots: [['THURSDAY', '14:00', '16:00']] },
  { who: 'omar', level: '5e année', help: [MICRO, DOCKER, POO], need: [], slots: [['TUESDAY', '10:00', '12:00'], ['FRIDAY', '16:00', '19:00']] },
  { who: 'teacher', level: 'Enseignante', help: [], slots: [] },
  { who: 'hatem', level: 'Enseignant', help: [], slots: [] },
  { who: 'leila', level: 'Enseignante', help: [], slots: [] },
]

// [etudiant, tuteur, cours, sujet, jour, heure, minutes, etat]
// etat : une note de 1 a 5 (seance terminee), 'DONE' (terminee, pas encore notee), 'PLANNED' ou 'CANCELLED'
export const SESSIONS = [
  ['amine', 'student2', SQL, 'Différence entre INNER JOIN et LEFT JOIN', -14, 10, 60, 5],
  ['rania', 'ines', REACT, 'Comprendre useState avec un formulaire', -13, 14, 45, 5],
  ['student1', 'omar', DOCKER, 'Écrire mon premier Dockerfile', -12, 16, 60, 4],
  ['youssef', 'sarra', STATS, "Variance et écart-type avec un exemple", -11, 15, 45, 5],
  ['amine', 'youssef', ALGO, 'La complexité O(n) et O(n²)', -10, 16, 60, 4],
  ['rania', 'student1', GIT, 'Résoudre un conflit de fusion', -8, 16, 30, 5],
  ['mehdi', 'omar', MICRO, 'Le rôle de la Gateway et de Eureka', -7, 10, 75, 5],
  ['student2', 'ines', REACT, 'Appeler une API avec useEffect', -7, 14, 60, 4],
  ['ines', 'nour', SECU, 'Lire et vérifier un jeton JWT', -6, 17, 60, 5],
  ['student1', 'student2', DOCKER, 'Volumes et données qui disparaissent', -5, 10, 45, 5],
  ['sarra', 'mehdi', MONGO, 'Choisir entre documents imbriqués et références', -5, 15, 60, 4],
  ['rania', 'sarra', ALGEBRE, 'Multiplier deux matrices', -4, 11, 45, 5],
  ['amine', 'student2', SQL, 'GROUP BY et HAVING', -3, 10, 60, 4],
  ['mehdi', 'student2', MICRO, 'Envoyer un événement avec RabbitMQ', -1, 11, 60, 5],
  ['student1', 'omar', POO, 'Polymorphisme : exercices corrigés', -1, 16, 45, 5],
  ['rania', 'youssef', JAVA, 'Parcourir un tableau avec une boucle', -1, 17, 30, 'DONE'],
  ['youssef', 'student1', GIT, 'Créer une branche et une pull request', -2, 16, 30, 'CANCELLED'],
  ['student1', 'omar', POO, 'Interfaces et classes abstraites', 2, 16, 60, 'PLANNED'],
  ['amine', 'youssef', ALGO, 'Révision : arbres et piles', 3, 10, 60, 'PLANNED'],
  ['student2', 'ines', REACT, 'Organiser les composants de mon projet', 4, 14, 45, 'PLANNED'],
  ['rania', 'student1', GIT, 'Préparer le dépôt du mini-projet', 5, 16, 30, 'PLANNED'],
  ['ines', 'nour', SECU, 'Connexion avec Keycloak et PKCE', 6, 17, 60, 'PLANNED'],
]

// [etudiant, quiz, bonnes reponses, jour, heure]
export const ATTEMPTS = [
  ['student1', 'Git au quotidien', 3, -9, 18],
  ['student1', 'Les bases de la POO', 4, -6, 19],
  ['student1', 'Docker : les notions clés', 5, -4, 20],
  ['student2', 'SQL : jointures et calculs', 5, -12, 18],
  ['student2', 'Docker : les notions clés', 4, -8, 21],
  ['student2', 'Architecture microservices', 5, -3, 19],
  ['student2', 'React : composants et état', 3, -6, 20],
  ['ines', 'React : composants et état', 5, -11, 17],
  ['ines', 'Méthodes et codes HTTP', 5, -7, 18],
  ['ines', 'Jetons JWT et connexion', 3, -5, 21],
  ['ines', 'Tests automatiques : les bases', 4, -1, 18],
  ['amine', 'Introduction à Java', 2, -13, 19],
  ['amine', 'SQL : jointures et calculs', 2, -10, 20],
  ['amine', 'Complexité et structures de données', 3, -6, 18],
  ['amine', 'Git au quotidien', 4, -2, 19],
  ['sarra', 'Statistiques descriptives', 4, -12, 17],
  ['sarra', 'Python : listes et DataFrames', 5, -8, 19],
  ['sarra', 'Vecteurs et matrices', 5, -5, 18],
  ['sarra', 'Découvrir MongoDB', 3, -4, 20],
  ['youssef', 'Introduction à Java', 4, -13, 18],
  ['youssef', 'Complexité et structures de données', 5, -9, 17],
  ['youssef', 'Statistiques descriptives', 2, -7, 21],
  ['youssef', 'Les bases de la POO', 4, -1, 20],
  ['nour', 'Jetons JWT et connexion', 5, -10, 22],
  ['nour', 'Commandes Linux essentielles', 5, -6, 19],
  ['nour', 'Pannes et communication entre services', 4, -2, 21],
  ['mehdi', 'Découvrir MongoDB', 5, -11, 20],
  ['mehdi', 'Méthodes et codes HTTP', 4, -8, 18],
  ['mehdi', 'Architecture microservices', 3, -5, 19],
  ['mehdi', 'Tests automatiques : les bases', 5, -3, 18],
  ['rania', 'Git au quotidien', 2, -9, 20],
  ['rania', 'React : composants et état', 3, -7, 19],
  ['rania', 'Vecteurs et matrices', 3, -3, 17],
  ['rania', 'Introduction à Java', 3, -1, 19],
  ['omar', 'Architecture microservices', 5, -12, 21],
  ['omar', 'Pannes et communication entre services', 5, -9, 19],
  ['omar', 'Docker : les notions clés', 5, -4, 18],
]

// answers : [auteur, texte, acceptee ?, votants]
export const FORUM = [
  {
    who: 'amine', course: SQL, title: 'Pourquoi ma jointure affiche-t-elle des lignes en double ?', day: -13, hour: 11,
    content: "Je relie les tables client et commande. Certains clients apparaissent plusieurs fois dans le résultat. Où est mon erreur ?",
    answers: [
      ['student2', "Ce n'est pas une erreur : un client qui a trois commandes donne trois lignes, une par commande. Si vous voulez une ligne par client, utilisez GROUP BY client.id avec COUNT(*) pour compter ses commandes.", true, ['amine', 'rania', 'sarra']],
      ['hatem', "Évitez de corriger cela avec DISTINCT sans réfléchir : vous risquez de cacher un vrai problème, par exemple une condition de jointure oubliée.", false, ['student2', 'amine']],
    ],
  },
  {
    who: 'rania', course: REACT, title: "Mon composant s'affiche en boucle avec useEffect", day: -11, hour: 15,
    content: "J'appelle une API dans useEffect, puis je mets le résultat dans un état. La page envoie des demandes sans arrêt. Que faut-il changer ?",
    answers: [
      ['ines', "Ajoutez un tableau vide comme deuxième argument : useEffect(() => { ... }, []). Sans lui, l'effet repart après chaque affichage, et chaque affichage change l'état.", true, ['rania', 'student2', 'mehdi']],
    ],
  },
  {
    who: 'youssef', course: ALGO, title: 'ArrayList ou LinkedList : laquelle choisir ?', day: -10, hour: 9,
    content: "Les deux font la même chose dans mon programme. Y a-t-il une vraie différence de vitesse ?",
    answers: [
      ['hatem', "ArrayList dans la grande majorité des cas : lire l'élément numéro i est immédiat. LinkedList doit parcourir la liste pour l'atteindre. Elle est utile surtout pour ajouter ou retirer aux deux bouts, et ArrayDeque le fait souvent mieux.", true, ['youssef', 'amine', 'omar']],
      ['omar', "Vous pouvez le mesurer : lisez 100 000 éléments avec get(i) dans les deux listes, la différence se voit tout de suite.", false, ['youssef']],
    ],
  },
  {
    who: 'mehdi', course: REST, title: 'PUT ou PATCH pour modifier une donnée ?', day: -9, hour: 14,
    content: "Je veux changer seulement le titre d'un cours. Quelle méthode HTTP est la plus correcte ?",
    answers: [
      ['ines', "PATCH pour changer une partie, PUT pour remplacer tout l'objet. Avec PUT, un champ que vous n'envoyez pas peut être effacé.", true, ['mehdi', 'nour']],
    ],
  },
  {
    who: 'sarra', course: PYTHON, title: 'Comment traiter les valeurs manquantes dans un tableau ?', day: -8, hour: 10,
    content: "Mon fichier a environ 5 % de cases vides. Faut-il supprimer ces lignes ou les remplir ?",
    answers: [
      ['leila', "Cela dépend de la raison. Si les cases vides sont dues au hasard et peu nombreuses, dropna() suffit. Sinon, remplissez avec la médiane (fillna) et indiquez-le dans votre rapport.", true, ['sarra', 'youssef']],
      ['youssef', "Commencez par df.isna().sum() pour voir quelles colonnes sont concernées.", false, ['sarra', 'leila']],
    ],
  },
  {
    who: 'ines', course: SECU, title: 'Où garder le jeton JWT dans le navigateur ?', day: -6, hour: 12,
    content: "Je vois des exemples avec localStorage et d'autres avec un cookie. Quelle solution est la plus sûre ?",
    answers: [
      ['nour', "Un cookie HttpOnly ne peut pas être lu par un script : c'est plus sûr en cas de faille XSS, mais il faut alors se protéger contre le CSRF. Dans tous les cas, donnez une durée courte au jeton.", true, ['ines', 'mehdi', 'omar', 'student2']],
    ],
  },
  {
    who: 'rania', course: GIT, title: 'Comment annuler mon dernier commit sans perdre mon travail ?', day: -5, hour: 18,
    content: "J'ai fait un commit trop tôt, mais je ne l'ai pas encore envoyé sur GitHub.",
    answers: [
      ['student1', "git reset --soft HEAD~1 enlève le commit et garde vos fichiers modifiés. À utiliser seulement si le commit n'a pas encore été envoyé.", true, ['rania', 'amine']],
      ['nour', "S'il est déjà sur GitHub, préférez git revert : il crée un nouveau commit qui annule l'ancien, sans gêner les autres.", false, ['student1', 'rania']],
    ],
  },
  {
    who: 'amine', course: ALGEBRE, title: 'À quoi servent les matrices en informatique ?', day: -4, hour: 16,
    content: "Je comprends les calculs, mais je ne vois pas où on les utilise dans un vrai programme.",
    answers: [
      ['leila', "Partout où l'on transforme beaucoup de valeurs à la fois : tourner une image, déplacer un objet en 3D, recommander des films ou entraîner un modèle d'intelligence artificielle.", true, ['amine', 'sarra', 'rania']],
    ],
  },
  {
    who: 'student2', course: LINUX, title: 'Permission denied quand je lance mon script', day: -3, hour: 13,
    content: "J'ai écrit un fichier deploy.sh. Quand je tape ./deploy.sh, le terminal répond « Permission denied ».",
    answers: [
      ['nour', "Le fichier n'a pas le droit d'être exécuté. Tapez chmod +x deploy.sh une seule fois, puis relancez-le.", true, ['student2', 'omar']],
    ],
  },
  {
    who: 'mehdi', course: TESTS, title: 'Faut-il viser 100 % de couverture de tests ?', day: -2, hour: 17,
    content: "Mon équipe est à 72 %. Est-ce que cela vaut la peine d'aller jusqu'à 100 % ?",
    answers: [
      ['hatem', "Testez d'abord les règles importantes et les cas d'erreur. Une ligne exécutée par un test n'est pas forcément vérifiée : 75 % de tests utiles valent mieux que 100 % de tests vides."],
      ['ines', "Nous vérifions surtout que la couverture ne baisse pas d'une version à l'autre.", false, ['mehdi']],
    ],
  },
  {
    who: 'student1', course: POO, title: 'Quelle différence entre surcharge et redéfinition ?', day: -1, hour: 10,
    content: "Je confonds toujours les deux mots pendant les exercices.",
    answers: [
      ['omar', "Surcharge : même nom, paramètres différents, dans la même classe. Redéfinition : la classe fille réécrit une méthode de la classe parente avec les mêmes paramètres, et on ajoute @Override.", true, ['student1', 'amine']],
    ],
  },
  {
    who: 'rania', course: JAVA, title: 'Pourquoi comparer deux textes avec equals et pas avec == ?', day: -1, hour: 20,
    content: "Mon test if (nom == \"Rania\") est parfois faux alors que le texte est le même.",
    answers: [],
  },
]

// [auteur, message], dans l'ordre de la conversation
export const CHAT = [
  {
    course: SQL, day: -3, hour: 18, messages: [
      ['amine', 'Bonsoir, quelqu\'un a fait l\'exercice 4 sur les jointures ?'],
      ['student2', 'Oui ! Commencez par écrire la jointure seule, puis ajoutez le GROUP BY.'],
      ['amine', 'Merci, ça marche. J\'avais oublié la condition ON.'],
      ['hatem', 'Bon réflexe de tester étape par étape. Le quiz « SQL : jointures et calculs » reprend ce point.'],
    ],
  },
  {
    course: REACT, day: -2, hour: 15, messages: [
      ['rania', 'Est-ce qu\'il faut connaître JavaScript avant de commencer ce cours ?'],
      ['ines', 'Les bases suffisent : fonctions, tableaux et objets.'],
      ['ines', 'La méthode map() revient tout le temps, révisez-la en premier.'],
      ['rania', 'Parfait, je regarde ça ce soir.'],
    ],
  },
  {
    course: MICRO, day: -1, hour: 14, messages: [
      ['mehdi', 'Omar, dans quel ordre lances-tu les services ?'],
      ['omar', 'Le Config Server et Eureka d\'abord, puis la Gateway et les microservices.'],
      ['student2', 'Avec Docker Compose, depends_on et les healthcheck s\'en occupent.'],
      ['teacher', 'Exact. Vérifiez ensuite dans Eureka que chaque service est « UP ».'],
    ],
  },
  {
    course: DOCKER, day: -4, hour: 11, messages: [
      ['student1', 'Mon image fait 900 Mo, est-ce normal ?'],
      ['omar', 'C\'est beaucoup. Essayez une construction en deux étapes : une pour compiler, une pour exécuter.'],
      ['student1', 'Je suis descendue à 210 Mo, merci !'],
    ],
  },
  {
    course: PYTHON, day: -5, hour: 17, messages: [
      ['leila', 'Le jeu de données de la semaine est dans les ressources du cours.'],
      ['sarra', 'Merci ! On peut travailler à deux ?'],
      ['leila', 'Oui, en binôme. Indiquez les deux noms sur le rapport.'],
      ['youssef', 'Sarra, je suis partant si tu cherches quelqu\'un.'],
    ],
  },
]

// Quiz crees par MS5 a son premier demarrage : [question, bonne reponse]
export const OLD_QUIZZES = {
  'Introduction à Java': [
    ['Quelle est la différence entre == et .equals() en Java?', '== compare les références, .equals() compare les valeurs'],
    ['Quel mot-clé permet de créer une classe qui ne peut pas être instanciée?', 'abstract'],
    ['Quelle méthode doit obligatoirement être définie dans une classe Thread?', 'run()'],
    ['Quel est le résultat de 10 / 3 en Java?', '3'],
  ],
  'Statistiques descriptives': [
    ["Quelle mesure représente la valeur centrale d'un ensemble de données?", 'Moyenne'],
    ["Quel est le symbole de l'écart-type dans une population?", 'σ (sigma)'],
    ['Dans une distribution normale, quel pourcentage de données se trouve à ±1 écart-type de la moyenne?', '68%'],
    ['Quelle mesure de dispersion est la plus sensible aux valeurs extrêmes?', 'Variance'],
  ],
}
