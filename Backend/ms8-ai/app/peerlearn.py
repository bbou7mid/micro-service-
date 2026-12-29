"""Ce que l'assistant peut lire dans PeerLearn. Uniquement des lectures, avec le jeton de l'utilisateur."""
import asyncio
import re

import httpx2

NAMES = {
    "auth": "MS1 Comptes",
    "assessment": "MS5 Quiz", "course-resource": "MS3 Cours", "profile": "MS2 Profils",
    "tutoring": "MS4 Tutorat", "forum-chat": "MS7 Forum",
}
DAYS = {
    "MONDAY": "lundi", "TUESDAY": "mardi", "WEDNESDAY": "mercredi", "THURSDAY": "jeudi",
    "FRIDAY": "vendredi", "SATURDAY": "samedi", "SUNDAY": "dimanche",
}


LINK = re.compile(r"\[([^\]\n]+)\]\(([^)\n]*)\)")


def without_links(text: str) -> str:
    return LINK.sub(r"\1", text)


class ServiceError(Exception):
    """Un service n'a pas pu répondre ; le message est lisible par l'utilisateur et par l'IA."""


class PeerLearn:
    def __init__(self, http: httpx2.AsyncClient, resolve, user):
        self.http, self.resolve, self.user = http, resolve, user
        self.consulted: list[str] = []  # services qui ont répondu, dans l'ordre
        self.links = {"AIDE": "#/tutoring/ask", "COMPTES": "#/accounts"}

    def _link(self, path: str) -> str:
        """Code court donné à l'IA à la place de l'adresse : elle recopie mal les longues adresses."""
        known = next((code for code, link in self.links.items() if link == path), None)
        code = known or f"L{sum(c[0] == 'L' for c in self.links) + 1}"
        self.links[code] = path
        return code

    def write_links(self, text: str) -> str:
        """Remplace les codes par les vraies adresses ; un lien inconnu devient un simple texte."""
        def write(match):
            path = self.links.get(match[2].strip())
            return f"[{match[1]}]({path})" if path else match[1]
        return LINK.sub(write, text)

    async def _get(self, service: str, path: str, **params):
        name = NAMES[service]
        try:
            response = await self.http.get(
                f"{await self.resolve(service)}{path}", params=params, timeout=5,
                headers={"Authorization": self.user.authorization, "Accept": "application/json"})
        except httpx2.HTTPError as error:
            raise ServiceError(f"{name} ne répond pas.") from error
        if response.status_code == 403:
            raise ServiceError(f"{name} : cet utilisateur n'a pas le droit de voir ces données.")
        if response.status_code == 404:
            raise ServiceError(f"{name} : élément introuvable.")
        if not response.is_success:
            raise ServiceError(f"{name} a répondu avec l'erreur {response.status_code}.")
        if name not in self.consulted:
            self.consulted.append(name)
        return response.json()

    async def results(self) -> dict:
        if self.user.role != "STUDENT":
            raise ServiceError("Seuls les étudiants ont des résultats de quiz.")
        data = await self._get("assessment", f"/api/students/{self.user.id}/results")
        return {"moyenne": data["averageScore"], "resultats": [
            {"quiz": r["quizTitle"], "course_id": r["courseId"], "score_sur_100": r["score"],
             "reussi": r["passed"], "date": r["submittedAt"][:10]} for r in data["results"]]}

    async def accounts(self) -> dict:
        if self.user.role != "ADMIN":  # MS1 le refuse aussi
            raise ServiceError("Seul l'administrateur peut voir les comptes.")
        page = await self._get("auth", "/api/auth/accounts", size=100)
        # jamais les e-mails : ce texte part chez Google
        return {"total": page["totalElements"], "comptes": [
            {"nom": a["fullName"], "role": a["role"], "actif": a["enabled"]} for a in page["content"]]}

    async def courses(self, keyword: str) -> list[dict]:
        found = (await self._get("course-resource", "/api/courses", keyword=keyword, size=100))["content"]
        if not keyword.strip() or not found:  # rien trouvé : la liste des titres aide à choisir
            if not found:
                found = (await self._get("course-resource", "/api/courses", size=100))["content"]
            return [{"course_id": c["id"], "titre": c["title"], "lien": self._link(f"#/courses/{c['id']}")} for c in found]
        return [self._course(c) for c in found[:5]]

    async def course(self, course_id: int) -> dict:
        # la liste, et non /courses/{id} : cette adresse ajoute une vue au cours
        found = (await self._get("course-resource", "/api/courses", size=100))["content"]
        course = next((c for c in found if c["id"] == course_id), None)
        if course is None:
            raise ServiceError("MS3 Cours : ce cours n'existe pas.")
        return self._course(course)

    def _course(self, c: dict) -> dict:
        return {"course_id": c["id"], "titre": c["title"], "description": (c["description"] or "")[:600],
                "ressources": [r["title"] for r in c.get("resources") or []], "lien": self._link(f"#/courses/{c['id']}")}

    async def quizzes(self, course_id: int) -> list[dict]:
        return [{"quiz": q["title"], "difficulte": q["difficulty"], "questions": q["questionCount"],
                 "deja_passe": q["answered"], "lien": self._link(f"#/quiz/{q['id']}")}
                for q in await self._get("assessment", "/api/quizzes", courseId=course_id)]

    async def tutors(self, course_id: int) -> list[dict]:
        found, sessions = await asyncio.gather(
            self._get("profile", "/api/profiles/tutors", courseId=course_id),
            self._get("tutoring", "/api/tutoring/sessions"), return_exceptions=True)
        if isinstance(found, BaseException):
            raise found
        if isinstance(sessions, ServiceError):  # MS4 arrêté : on propose quand même les tuteurs
            sessions = []
        elif isinstance(sessions, BaseException):
            raise sessions
        found = [t for t in found if t["accountId"] != self.user.id]
        found.sort(key=lambda t: (t["rating"], t["ratingCount"]), reverse=True)
        return [{
            "nom": t["fullName"], "niveau": t["level"], "note_sur_5": t["rating"], "nombre_avis": t["ratingCount"],
            "disponibilites": [f"{DAYS.get(a['dayOfWeek'], a['dayOfWeek'])} {a['startTime'][:5]}-{a['endTime'][:5]}"
                               for a in t["availabilities"]],
            "seances_deja_faites_ensemble": sum(
                s["tutorId"] == t["id"] and s["status"] == "DONE" and s["helpRequest"]["studentId"] == self.user.id
                for s in sessions),
        } for t in found[:5]]

    async def questions(self, course_id: int) -> list[dict]:
        page = await self._get("forum-chat", "/api/forum/questions", courseId=course_id, size=5)
        return [{"titre": q["title"], "texte": q["content"][:300], "reponses": q["answerCount"],
                 "lien": self._link(f"#/forum/{q['id']}")} for q in page["content"]]
