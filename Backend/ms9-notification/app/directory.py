"""Ce qui manque dans les événements : le profil de l'utilisateur (MS2) et le titre des cours (MS3)."""
import logging
import time

import httpx2

log = logging.getLogger("ms9")
KEEP = 60


class Directory:
    def __init__(self, http: httpx2.AsyncClient, resolve):
        self.http, self.resolve = http, resolve
        self.profiles: dict[int, tuple[float, int | None]] = {}
        self.titles: dict[int, str] = {}
        self.titles_at = float("-inf")

    async def _get(self, service: str, path: str, user, **params):
        return await self.http.get(f"{await self.resolve(service)}{path}", params=params, timeout=3,
                                   headers={"Authorization": user.authorization, "Accept": "application/json"})

    async def profile_id(self, user) -> int | None:
        known = self.profiles.get(user.id)
        if known and time.monotonic() - known[0] < KEEP:
            return known[1]
        try:
            response = await self._get("profile", f"/api/profiles/by-account/{user.id}", user)
            if response.status_code != 404:
                response.raise_for_status()
            found = response.json()["id"] if response.is_success else None
        except httpx2.HTTPError as error:  # MS2 arrêté : les autres notifications restent visibles
            log.warning("MS2 ne répond pas : %r", error)
            return known[1] if known else None
        self.profiles[user.id] = (time.monotonic(), found)
        return found

    async def course(self, course_id: int, user) -> str:
        if course_id not in self.titles or time.monotonic() - self.titles_at > KEEP:
            if time.monotonic() - self.titles_at > 5:  # un cours supprimé ne provoque pas un appel à chaque fois
                self.titles_at = time.monotonic()
                try:
                    response = await self._get("course-resource", "/api/courses", user, size=100)
                    response.raise_for_status()
                    self.titles.update({c["id"]: c["title"] for c in response.json()["content"]})
                except httpx2.HTTPError as error:
                    log.warning("MS3 ne répond pas : %r", error)
        return self.titles.get(course_id, "Un cours")
