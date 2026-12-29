"""Les notifications dans MongoDB. L'identifiant vient de l'événement : reçu deux fois, il ne compte qu'une fois."""
from datetime import datetime, timedelta, timezone

from pymongo import AsyncMongoClient

KEEP = timedelta(days=90)


class Store:
    def __init__(self, uri: str):
        self.client = AsyncMongoClient(uri, serverSelectionTimeoutMS=3000, tz_aware=True)
        self.items = self.client.get_default_database()["notifications"]

    async def prepare(self):
        await self.items.create_index("createdAt", expireAfterSeconds=int(KEEP.total_seconds()))
        await self.items.create_index([("to", 1), ("createdAt", -1)])

    async def alive(self) -> bool:
        try:
            await self.client.admin.command("ping")
            return True
        except Exception:  # noqa: BLE001 - toute panne de la base donne DOWN
            return False

    async def add(self, notifications: list[dict]) -> int:
        added = 0
        for n in notifications:
            result = await self.items.update_one({"_id": n["_id"]}, {"$setOnInsert": {
                **{k: v for k, v in n.items() if k != "_id"}, "createdAt": datetime.now(timezone.utc), "readBy": [],
            }}, upsert=True)
            added += result.upserted_id is not None
        return added

    @staticmethod
    def _mine(user, profile_id: int | None) -> dict:
        to = [f"account:{user.id}", f"role:{user.role}", "all"]
        if profile_id:
            to.append(f"profile:{profile_id}")
        return {"to": {"$in": to}, "exclude": {"$ne": user.id}}

    async def last(self, user, profile_id: int | None, size: int) -> tuple[list[dict], int]:
        mine = self._mine(user, profile_id)
        found = await self.items.find(mine).sort([("createdAt", -1), ("_id", 1)]).limit(size).to_list()
        return found, await self.items.count_documents({**mine, "readBy": {"$ne": user.id}})

    async def read(self, user, profile_id: int | None, notification_id: str | None = None) -> bool:
        """Marque une notification lue, ou toutes. False si elle n'existe pas pour cet utilisateur."""
        mine = self._mine(user, profile_id)
        if notification_id is not None:
            mine["_id"] = notification_id
        result = await self.items.update_many(mine, {"$addToSet": {"readBy": user.id}})
        return result.matched_count > 0
