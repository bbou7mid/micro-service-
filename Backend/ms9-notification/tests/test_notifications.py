"""Avec un vrai MongoDB (MONGO_URI). RabbitMQ, MS2 et MS3 sont remplacés par de fausses réponses."""
import asyncio
import json
import os
import time
import uuid

import httpx2
import jwt
import pytest

from app.config import Config
from app.events import notifications_for
from app.main import create_app

MONGO = os.getenv("MONGO_URI", "mongodb://localhost:27017")
QUIZ = {"attemptId": 1, "quizId": 2, "courseId": 16, "studentId": 3, "score": 80.0, "passed": True}


class Message:
    def __init__(self, kind, event):
        self.routing_key, self.body, self.done = kind, event if isinstance(event, bytes) else json.dumps(event), None

    async def ack(self):
        self.done = "ack"

    async def reject(self, requeue):
        self.done = f"reject requeue={requeue}"


def others(stopped=False):
    def handle(request):
        path = request.url.path
        if stopped:
            raise httpx2.ConnectError("stopped")
        if path.startswith("/eureka/apps/"):
            return httpx2.Response(200, json={"application": {"instance": {
                "status": "UP", "ipAddr": "service", "port": {"$": 80}}}})
        if path == "/api/profiles/by-account/9":
            return httpx2.Response(200, json={"id": 75})
        if path == "/api/courses":
            return httpx2.Response(200, json={"content": [{"id": 16, "title": "SQL"}]})
        return httpx2.Response(404)
    return httpx2.AsyncClient(transport=httpx2.MockTransport(handle))


def run(scenario, stopped=False):
    async def main():
        config = Config(mongo_uri=f"{MONGO}/test_{uuid.uuid4().hex}")
        app = create_app(config, others(stopped))
        store = app.state.broker.store
        await store.prepare()

        async def event(kind, content):
            message = Message(kind, content)
            await app.state.broker.handle(message)
            return message.done

        async with httpx2.AsyncClient(transport=httpx2.ASGITransport(app=app), base_url="http://ms9") as client:
            async def call(method, path, account=3, role="STUDENT"):
                token = jwt.encode({"accountId": account, "role": role, "exp": time.time() + 60}, config.jwt_secret, "HS256")
                return await client.request(method, f"/api/notifications{path}", headers={"Authorization": f"Bearer {token}"})
            try:
                await scenario(event, call, client)
            finally:
                await store.client.drop_database(store.items.database.name)
                await store.client.close()
    asyncio.run(main())


def test_a_quiz_result_is_only_for_its_student_and_counts_once():
    async def scenario(event, call, _):
        assert [await event("QuizSubmitted", QUIZ) for _ in range(2)] == ["ack", "ack"]
        body = (await call("GET", "")).json()
        assert body["unread"] == 1 and len(body["items"]) == 1
        assert body["items"][0]["title"] == "Quiz corrigé : 80 / 100"
        assert body["items"][0]["text"] == "SQL. Bravo, quiz réussi !"
        assert (await call("GET", "", 4)).json() == {"unread": 0, "items": []}
        assert (await call("POST", "/quiz:1/read", 4)).status_code == 404  # celle d'un autre
        assert (await call("POST", "/quiz:1/read")).status_code == 204
        body = (await call("GET", "")).json()
        assert body["unread"] == 0 and body["items"][0]["read"] is True
    run(scenario)


def test_the_tutor_is_found_by_profile():
    async def scenario(event, call, _):
        await event("SessionRated", {"sessionId": 5, "tutorId": 75, "rating": 4})
        await event("SessionCompleted", {"sessionId": 5, "tutorId": 75, "studentId": 3, "courseId": 16})
        assert [n["title"] for n in (await call("GET", "", 9)).json()["items"]] == ["Séance terminée", "Nouvelle note"]
        assert "note à votre tuteur" in (await call("GET", "")).json()["items"][0]["text"]
    run(scenario)


def test_a_course_is_for_everyone_and_read_by_each_one():
    async def scenario(event, call, _):
        await event("CourseCreated", {"courseId": 20, "title": "Docker", "moduleId": 1})
        await event("PostCreated", {"postId": "abc", "authorId": 8, "courseId": 99})
        await call("POST", "/read-all", 3)
        assert (await call("GET", "", 3)).json()["unread"] == 0
        assert (await call("GET", "", 4)).json()["unread"] == 1
        assert (await call("GET", "", 7, "TEACHER")).json()["unread"] == 2
        assert (await call("GET", "", 8, "TEACHER")).json()["unread"] == 1  # l'auteur n'est pas prévenu
    run(scenario)


def test_stopped_services_and_bad_messages():
    async def scenario(event, call, client):
        assert await event("QuizSubmitted", b"{") == "reject requeue=False"
        assert await event("QuizSubmitted", {"attemptId": 1}) == "reject requeue=False"
        await event("QuizSubmitted", QUIZ)
        assert (await call("GET", "")).json()["items"][0]["text"].startswith("Un cours.")
        assert (await call("GET", "?size=0")).status_code == 400
        assert (await client.get("/api/notifications")).status_code == 401
        assert (await client.get("/actuator/health")).json() == {"status": "UP"}
        assert "/api/notifications" in (await client.get("/v3/api-docs")).json()["paths"]
    run(scenario, stopped=True)


@pytest.mark.parametrize("role, word", [("STUDENT", "étudiant"), (None, "inconnu")])
def test_a_new_account_never_shows_the_email(role, word):
    made = notifications_for("AccountRegistered", {
        "accountId": 4, "fullName": "Rania", "email": "secret@x.tn", "role": role})
    assert [n["to"] for n in made] == ["account:4", "role:ADMIN"]
    assert word in made[1]["text"] and "secret" not in json.dumps(made)
