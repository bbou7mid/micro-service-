"""MS8 : assistant IA de PeerLearn. POST /api/ai/chat"""
import asyncio
import logging
import time
from collections import defaultdict, deque
from contextlib import asynccontextmanager
from datetime import datetime, timezone
from http import HTTPStatus
from typing import Annotated, Literal

import httpx2
from fastapi import Depends, FastAPI, HTTPException, Request, Response
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from fastapi.security import HTTPBearer
from prometheus_client import CONTENT_TYPE_LATEST, CollectorRegistry, Counter, Histogram, generate_latest
from pydantic import BaseModel, Field
from starlette.exceptions import HTTPException as StarletteHTTPException

from .assistant import AiError, answer_without_ai, ask_ai
from .auth import Authenticator, User
from .config import Config, load_config
from .eureka import Eureka
from .peerlearn import PeerLearn

log = logging.getLogger("ms8")


class Message(BaseModel):
    role: Literal["user", "assistant"]
    content: str = Field(min_length=1, max_length=4000)


class ChatRequest(BaseModel):
    messages: list[Message] = Field(min_length=1, max_length=20, description="La conversation, la plus récente à la fin")


class ChatResponse(BaseModel):
    answer: str
    ai: bool = Field(description="false : réponse faite sans IA, avec des règles simples")
    reason: str | None = Field(description="Pourquoi l'IA n'a pas répondu")
    services: list[str] = Field(description="Services consultés pour cette réponse")


class Limiter:
    """Nombre de questions par utilisateur : l'offre gratuite est limitée."""

    def __init__(self, per_minute: int, per_day: int):
        self.limits = ((60, per_minute), (86400, per_day))
        self.history = defaultdict(deque)

    def check(self, user_id: int):
        now, past = time.monotonic(), self.history[user_id]
        while past and now - past[0] > 86400:
            past.popleft()
        for seconds, limit in self.limits:
            if sum(now - t < seconds for t in past) >= limit:
                raise HTTPException(429, "Too many questions", {"Retry-After": str(seconds)})
        past.append(now)


def create_app(config: Config | None = None, http: httpx2.AsyncClient | None = None) -> FastAPI:
    logging.basicConfig(level=logging.INFO, format="%(levelname)s %(message)s")
    logging.getLogger("httpx2").setLevel(logging.WARNING)
    config = config or load_config()
    http = http or httpx2.AsyncClient()
    eureka = Eureka(config.eureka_url, config.eureka_enabled, config.port, http)
    authenticate = Authenticator(config)
    limiter = Limiter(config.per_minute, config.per_day)

    @asynccontextmanager
    async def lifespan(_):
        log.info("Assistant : %s", ", ".join(config.models) if config.api_key else "sans IA (GEMINI_API_KEY est vide)")
        eureka.start()
        yield
        await eureka.stop()
        await http.aclose()

    app = FastAPI(title="MS8 - Assistant IA", version="1.0", lifespan=lifespan,
                  description="Répond aux étudiants avec Gemini et les données de MS2, MS3, MS4, MS5 et MS7.",
                  openapi_url="/v3/api-docs", docs_url="/swagger-ui.html", redoc_url=None)

    registry = CollectorRegistry()
    # même nom que dans les services Spring
    requests = Histogram("http_server_requests_seconds", "Duree des requetes HTTP",
                         ["application", "method", "uri", "status"], registry=registry)
    answers = Counter("ai_answers", "Reponses de l'assistant", ["application", "ai"], registry=registry)

    @app.middleware("http")
    async def measure(request: Request, call_next):
        start, status = time.perf_counter(), 500
        try:
            response = await call_next(request)
            status = response.status_code
            return response
        finally:
            uri = getattr(request.scope.get("route"), "path", "autre")
            requests.labels("ai", request.method, uri, status).observe(time.perf_counter() - start)

    # toutes les erreurs ont la même forme que dans les services Spring
    def problem(request, status, message, headers=None):
        return JSONResponse({
            "timestamp": datetime.now(timezone.utc).replace(tzinfo=None).isoformat(), "status": status,
            "error": HTTPStatus(status).phrase, "message": message, "path": request.url.path,
        }, status, headers)

    @app.exception_handler(StarletteHTTPException)
    async def http_error(request, error):
        return problem(request, error.status_code, error.detail, error.headers)

    @app.exception_handler(RequestValidationError)
    async def invalid(request, _):
        return problem(request, 400, "Validation failed")

    async def current_user(request: Request, _=Depends(HTTPBearer(auto_error=False))) -> User:
        return await authenticate(request.headers.get("Authorization"))

    @app.get("/actuator/health", include_in_schema=False)
    async def health():
        return {"status": "UP"}

    @app.get("/actuator/info", include_in_schema=False)
    async def info():
        return {"service": "ai", "language": "Python", "ai": bool(config.api_key)}

    @app.get("/actuator/prometheus", include_in_schema=False)
    async def metrics():
        return Response(generate_latest(registry), media_type=CONTENT_TYPE_LATEST)

    @app.post("/api/ai/chat", tags=["Assistant"], summary="Poser une question à l'assistant")
    async def chat(body: ChatRequest, user: Annotated[User, Depends(current_user)]) -> ChatResponse:
        messages = [m.model_dump() for m in body.messages]
        while messages and messages[0]["role"] != "user":  # une conversation commence par l'utilisateur
            messages.pop(0)
        if not messages or messages[-1]["role"] != "user":
            raise HTTPException(400, "The last message must come from the user")
        limiter.check(user.id)

        data = PeerLearn(http, eureka.resolve, user)
        reason = "La clé de l'IA n'est pas encore installée."
        if config.api_key:
            try:
                async with asyncio.timeout(100):
                    text = await ask_ai(http, config, messages, data)
                answers.labels("ai", "true").inc()
                return ChatResponse(answer=text, ai=True, reason=None, services=data.consulted)
            except AiError as error:
                reason = str(error)
            except TimeoutError:
                log.warning("L'IA n'a pas répondu : délai dépassé")
                reason = "L'IA met trop de temps à répondre."
            data = PeerLearn(http, eureka.resolve, user)
        text = await answer_without_ai(data)
        answers.labels("ai", "false").inc()
        return ChatResponse(answer=text, ai=False, reason=reason, services=data.consulted)

    return app
