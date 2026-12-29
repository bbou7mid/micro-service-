"""Transforme un événement RabbitMQ en notifications.

Destinataire ("to") : account:3 (un compte), profile:75 (un tuteur, connu par son numéro de profil MS2),
role:TEACHER (tous les enseignants) ou all (tout le monde).
{cours} est remplacé par le titre du cours quand la notification est lue.
"""

ROLES = {"STUDENT": "étudiant", "TEACHER": "enseignant", "ADMIN": "administrateur"}


def _account_registered(e: dict) -> list[dict]:
    return [
        {"_id": f"welcome:{e['accountId']}", "to": f"account:{e['accountId']}", "title": "Bienvenue sur PeerLearn !",
         "text": "Complétez votre profil pour trouver un tuteur.", "link": "#/profile"},
        {"_id": f"account:{e['accountId']}", "to": "role:ADMIN", "title": "Nouveau compte",
         "text": f"{e['fullName']} s'est inscrit ({ROLES.get(e.get('role'), 'rôle inconnu')}).", "link": "#/accounts",
         "exclude": e["accountId"]},
    ]


def _course_created(e: dict) -> list[dict]:
    return [{"_id": f"course:{e['courseId']}", "to": "all", "title": "Nouveau cours", "text": e["title"],
             "link": f"#/courses/{e['courseId']}"}]


def _quiz_submitted(e: dict) -> list[dict]:
    advice = "Bravo, quiz réussi !" if e["passed"] else "Revoyez le cours, vous allez progresser."
    return [{"_id": f"quiz:{e['attemptId']}", "to": f"account:{e['studentId']}",
             "title": f"Quiz corrigé : {e['score']:g} / 100", "text": f"{{cours}}. {advice}",
             "courseId": e["courseId"], "link": f"#/courses/{e['courseId']}"}]


def _session_completed(e: dict) -> list[dict]:
    common = {"title": "Séance terminée", "courseId": e["courseId"], "link": "#/tutoring"}
    return [
        {**common, "_id": f"session:{e['sessionId']}:student", "to": f"account:{e['studentId']}",
         "text": "{cours}. Donnez une note à votre tuteur."},
        {**common, "_id": f"session:{e['sessionId']}:tutor", "to": f"profile:{e['tutorId']}",
         "text": "{cours}. Merci pour votre aide !"},
    ]


def _session_rated(e: dict) -> list[dict]:
    return [{"_id": f"rating:{e['sessionId']}", "to": f"profile:{e['tutorId']}", "title": "Nouvelle note",
             "text": f"Un étudiant vous a donné {e['rating']} / 5.", "link": "#/profile"}]


def _post_created(e: dict) -> list[dict]:
    return [{"_id": f"post:{e['postId']}", "to": "role:TEACHER", "title": "Nouvelle question sur le forum",
             "text": "{cours}", "courseId": e["courseId"], "link": f"#/forum/{e['postId']}", "exclude": e["authorId"]}]


HANDLERS = {
    "AccountRegistered": _account_registered, "CourseCreated": _course_created, "QuizSubmitted": _quiz_submitted,
    "SessionCompleted": _session_completed, "SessionRated": _session_rated, "PostCreated": _post_created,
}


def notifications_for(kind: str, event: dict) -> list[dict]:
    """Lève KeyError, TypeError ou ValueError si l'événement est mal formé."""
    return [{"type": kind, **n} for n in HANDLERS[kind](event)]
