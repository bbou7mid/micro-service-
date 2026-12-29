"""L'IA et les autres services sont remplacés par de fausses réponses : aucun appel sur Internet."""
import json
import time

import httpx2
import jwt
import pytest
from fastapi.testclient import TestClient

from app.config import Config
from app.main import create_app

CONFIG = Config(per_minute=3)
WITH_KEY = Config(per_minute=3, api_key="cle-test", models=("un", "deux"))
SERVICES = {
    "AUTH": {"/api/auth/accounts": {"totalElements": 1, "content": [
        {"id": 1, "email": "secret@x.tn", "fullName": "Malek", "role": "ADMIN", "enabled": True}]}},
    "ASSESSMENT": {"/api/students/3/results": {"averageScore": 40, "results": [
        {"quizTitle": "SQL", "courseId": 16, "score": 40, "passed": False, "submittedAt": "2026-12-20T10:00:00"}]}},
    "COURSE-RESOURCE": {"/api/courses": {"content": [
        {"id": 16, "title": "Bases de données", "description": "SQL", "resources": [{"title": "Exercices"}]}]}},
    "PROFILE": {"/api/profiles/tutors": [
        {"id": 7, "accountId": 9, "fullName": "Rania", "level": "3e année", "rating": 4.5, "ratingCount": 2,
         "availabilities": [{"dayOfWeek": "MONDAY", "startTime": "16:00:00", "endTime": "18:00:00"}]},
        {"id": 8, "accountId": 3, "fullName": "Moi", "level": "3e année", "rating": 5, "ratingCount": 9,
         "availabilities": []}]},
    "TUTORING": {"/api/tutoring/sessions": []},
    "FORUM-CHAT": {"/api/forum/questions": {"content": [
        {"id": "abc", "title": "Une jointure ?", "content": "Aide", "answerCount": 1}]}},
}


def token(**claims):
    return "Bearer " + jwt.encode(
        {"accountId": 3, "role": "STUDENT", "exp": time.time() + 600, **claims}, CONFIG.jwt_secret, "HS256")


def platform(seen, stopped=(), replies=(), sent=None):
    replies = list(replies)

    def handle(request):
        if request.url.path.endswith("/chat/completions"):
            sent.append(json.loads(request.content))
            reply = replies.pop(0)
            if isinstance(reply, tuple):
                return httpx2.Response(reply[0], json={"error": {"message": reply[1]}})
            return httpx2.Response(200, json={"choices": [reply]})
        path = request.url.path
        if path.startswith("/eureka/apps/"):
            name = path.rsplit("/", 1)[1]
            return httpx2.Response(200, json={"application": {"instance": {
                "status": "UP", "ipAddr": name.lower(), "port": {"$": 80}}}})
        name = request.url.host.upper()
        if name in stopped:
            raise httpx2.ConnectError("stopped")
        seen.append((name, request.method, request.headers["Authorization"]))
        return httpx2.Response(200, json=SERVICES[name][path])
    return httpx2.AsyncClient(transport=httpx2.MockTransport(handle))


def calls(*wanted):
    return {"finish_reason": "tool_calls", "message": {"role": "assistant", "tool_calls": [
        {"id": f"id_{name}", "type": "function", "extra_content": {"signature": name},
         "function": {"name": name, "arguments": json.dumps(arguments)}} for name, arguments in wanted]}}


def says(text, reason="stop"):
    return {"finish_reason": reason, "message": {"role": "assistant", "content": text}}


def ask(app, text="J'ai raté mon quiz SQL", auth=None):
    with TestClient(app) as client:
        return client.post("/api/ai/chat", json={"messages": [{"role": "user", "content": text}]},
                           headers={"Authorization": auth or token()})


def test_the_ai_uses_the_services_with_the_token_of_the_user():
    seen, sent, course = [], [], {"course_id": 16}
    first = calls(("mes_resultats", {}))
    replies = [first, calls(("detail_cours", course), ("trouver_tuteurs", course), ("questions_du_forum", course)),
               says("Revoyez les jointures.")]
    auth = token()
    body = ask(create_app(WITH_KEY, platform(seen, (), replies, sent)), auth=auth).json()
    assert body["answer"] == "Revoyez les jointures." and body["ai"] is True
    assert set(body["services"]) == {"MS5 Quiz", "MS3 Cours", "MS2 Profils", "MS4 Tutorat", "MS7 Forum"}
    assert all(method == "GET" and used == auth for _, method, used in seen)
    results = [json.loads(m["content"]) for m in sent[2]["messages"] if m["role"] == "tool"]
    assert [t["nom"] for t in results[2]] == ["Rania"]  # on ne se propose pas soi-même
    assert first["message"] in sent[1]["messages"]  # la signature de Gemini revient sans changement
    assert auth.split()[1] not in json.dumps(sent)  # le jeton ne part jamais chez l'IA


def test_a_stopped_service_or_a_bad_call_does_not_stop_the_answer():
    sent = []
    replies = [calls(("questions_du_forum", {"course_id": 16}), ("detail_cours", {}), ("supprimer", {})), says("ok")]
    body = ask(create_app(WITH_KEY, platform([], {"FORUM-CHAT"}, replies, sent))).json()
    assert body["answer"] == "ok" and body["services"] == []
    results = [m["content"] for m in sent[1]["messages"] if m["role"] == "tool"]
    assert results == ["Erreur : MS7 Forum ne répond pas.", "Erreur : arguments invalides.",
                       "Erreur : cet outil n'existe pas."]


def test_links_are_written_by_the_service():
    replies = [calls(("detail_cours", {"course_id": 16})), says("[Cours](L1), [Aide](AIDE), [Faux](https://x.tn/#/courses/9)")]
    sent = []
    with TestClient(create_app(WITH_KEY, platform([], (), replies, sent))) as client:
        body = client.post("/api/ai/chat", headers={"Authorization": token()}, json={"messages": [
            {"role": "user", "content": "a"}, {"role": "assistant", "content": "Voir [SQL](#/courses/16)"},
            {"role": "user", "content": "b"}]}).json()
    assert body["answer"] == "[Cours](#/courses/16), [Aide](#/tutoring/ask), Faux"
    assert sent[0]["messages"][2]["content"] == "Voir SQL"


def test_only_the_admin_sees_the_accounts_and_never_the_emails():
    for role, expected in (("ADMIN", "Malek"), ("STUDENT", "Seul l'administrateur")):
        sent = []
        app = create_app(WITH_KEY, platform([], (), [calls(("comptes", {})), says("ok")], sent))
        body = ask(app, auth=token(role=role)).json()
        assert expected in sent[1]["messages"][-1]["content"] and "secret@x.tn" not in json.dumps(sent)
        assert (body["services"] == ["MS1 Comptes"]) == (role == "ADMIN")
        assert ("comptes" in [t["function"]["name"] for t in sent[0]["tools"]]) == (role == "ADMIN")


def test_the_ai_cannot_loop_forever():
    sent = []
    body = ask(create_app(WITH_KEY, platform([], (), [calls(("mes_resultats", {}))] * 20, sent))).json()
    assert len(sent) == 6 and "pas réussi" in body["answer"]


def test_without_key_the_answer_says_it_is_not_ai():
    body = ask(create_app(CONFIG, platform([]))).json()
    assert body["ai"] is False and "clé" in body["reason"]
    assert "#/courses/16" in body["answer"] and "Rania" in body["answer"] and "#/forum/abc" in body["answer"]


def test_without_key_a_teacher_has_a_clear_answer():
    body = ask(create_app(CONFIG, platform([])), auth=token(role="TEACHER")).json()
    assert "seulement aider un étudiant" in body["answer"] and body["services"] == []


@pytest.mark.parametrize("replies, reason", [
    ([(400, "API key not valid")], "clé"), ([(429, "quota"), (429, "quota")], "limite gratuite"), ([(503, "x"), (503, "x")], "surchargée"),
])
def test_ai_in_error(replies, reason):
    body = ask(create_app(WITH_KEY, platform([], (), replies, []))).json()
    assert body["ai"] is False and reason in body["reason"] and "#/courses/16" in body["answer"]


def test_the_next_model_answers_and_a_refusal_is_polite():
    sent = []
    replies = [calls(("mes_resultats", {})), (503, "x"), says("", "content_filter")]
    body = ask(create_app(WITH_KEY, platform([], (), replies, sent))).json()
    assert [s["model"] for s in sent] == ["un", "un", "deux"]
    assert len(sent[2]["messages"]) == 2  # le modèle suivant reprend la question au début
    assert body["ai"] is True and "Je ne peux pas" in body["answer"]


def test_token_is_checked():
    app = create_app(CONFIG, platform([]))
    assert ask(app, auth="Bearer faux").status_code == 401
    assert ask(create_app(CONFIG, platform([])), auth=token(exp=1)).status_code == 401
    assert ask(create_app(CONFIG, platform([])), auth=token(accountId=None)).status_code == 403


def test_bad_questions_and_limit():
    with TestClient(create_app(CONFIG, platform([]))) as client:
        def post(messages):
            return client.post("/api/ai/chat", json={"messages": messages}, headers={"Authorization": token()})
        assert post([]).status_code == 400
        assert post([{"role": "user", "content": "x" * 4001}]).status_code == 400
        assert post([{"role": "system", "content": "x"}]).status_code == 400
        assert post([{"role": "assistant", "content": "x"}]).status_code == 400
        question = [{"role": "user", "content": "aide"}]
        assert [post(question).status_code for _ in range(4)] == [200, 200, 200, 429]
        assert client.get("/actuator/health").json() == {"status": "UP"}
        assert 'uri="/api/ai/chat"' in client.get("/actuator/prometheus").text
        assert "/api/ai/chat" in client.get("/v3/api-docs").json()["paths"]
