"""MS9 : notifications de PeerLearn, créées à partir des événements RabbitMQ."""
import logging
import time
from contextlib import asynccontextmanager
from datetime import datetime, timezone
from http import HTTPStatus
from typing import Annotated

import httpx2
from fastapi import Depends, FastAPI, HTTPException, Query, Request, Response
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from fastapi.security import HTTPBearer
from prometheus_client import CONTENT_TYPE_LATEST, CollectorRegistry, Counter, Histogram, generate_latest
from pydantic import BaseModel
from pymongo.errors import PyMongoError
from starlette.exceptions import HTTPException as StarletteHTTPException

from .auth import Authenticator, User
from .broker import Broker
from .config import Config, load_config
from .directory import Directory
from .eureka import Eureka
from .store import Store

log = logging.getLogger("ms9")


class Notification(BaseModel):
    id: str
    type: str
    title: str
    text: str
    link: str
    createdAt: datetime
    read: bool


class Notifications(BaseModel):
    unread: int
    items: list[Notification]


def create_app(config: Config | None = None, http: httpx2.AsyncClient | None = None) -> FastAPI:
    logging.basicConfig(level=logging.INFO, format="%(levelname)s %(message)s")
    for noisy in ("httpx2", "aiormq", "aio_pika"):
        logging.getLogger(noisy).setLevel(logging.ERROR)
    config = config or load_config()
    http = http or httpx2.AsyncClient()

    registry = CollectorRegistry()
    # même nom que dans les services Spring
    requests = Histogram("http_server_requests_seconds", "Duree des requetes HTTP",
                         ["application", "method", "uri", "status"], registry=registry)
    created = Counter("notifications_created", "Notifications creees", ["application", "event"], registry=registry)

    store = Store(config.mongo_uri)
    broker = Broker(config.rabbit_url, store, lambda kind, added: created.labels("notification", kind).inc(added))
    eureka = Eureka(config.eureka_url, config.eureka_enabled, config.port, http)
    directory = Directory(http, eureka.resolve)
    authenticate = Authenticator(config)

    @asynccontextmanager
    async def lifespan(_):
        try:
            await store.prepare()
        except PyMongoError as error:
            log.warning("MongoDB indisponible au démarrage : %s", type(error).__name__)
        if config.rabbit_enabled:
            broker.start()
        eureka.start()
        yield
        await eureka.stop()
        await broker.stop()
        await store.client.close()
        await http.aclose()

    app = FastAPI(title="MS9 - Notifications", version="1.0", lifespan=lifespan,
                  description="Crée les notifications à partir des événements RabbitMQ des autres services.",
                  openapi_url="/v3/api-docs", docs_url="/swagger-ui.html", redoc_url=None)
    app.state.broker = broker

    @app.middleware("http")
    async def measure(request: Request, call_next):
        start, status = time.perf_counter(), 500
        try:
            response = await call_next(request)
            status = response.status_code
            return response
        finally:
            uri = getattr(request.scope.get("route"), "path", "autre")
            requests.labels("notification", request.method, uri, status).observe(time.perf_counter() - start)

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

    @app.exception_handler(PyMongoError)
    async def database_error(request, error):
        log.warning("MongoDB : %s", type(error).__name__)
        return problem(request, 503, "Database is unavailable")

    async def current_user(request: Request, _=Depends(HTTPBearer(auto_error=False))) -> User:
        return await authenticate(request.headers.get("Authorization"))

    Me = Annotated[User, Depends(current_user)]

    @app.get("/actuator/health", include_in_schema=False)
    async def health():
        up = await store.alive()
        return JSONResponse({"status": "UP" if up else "DOWN"}, 200 if up else 503)

    @app.get("/actuator/info", include_in_schema=False)
    async def info():
        return {"service": "notification", "language": "Python"}

    @app.get("/actuator/prometheus", include_in_schema=False)
    async def metrics():
        return Response(generate_latest(registry), media_type=CONTENT_TYPE_LATEST)

    @app.get("/api/notifications", tags=["Notifications"], summary="Mes dernières notifications")
    async def mine(user: Me, size: Annotated[int, Query(ge=1, le=50)] = 20) -> Notifications:
        found, unread = await store.last(user, await directory.profile_id(user), size)
        items = []
        for n in found:
            text = n["text"]
            if "courseId" in n:
                text = text.replace("{cours}", await directory.course(n["courseId"], user))
            items.append(Notification(id=n["_id"], type=n["type"], title=n["title"], text=text, link=n["link"],
                                      createdAt=n["createdAt"], read=user.id in n["readBy"]))
        return Notifications(unread=unread, items=items)

    @app.post("/api/notifications/read-all", tags=["Notifications"], status_code=204, summary="Tout marquer comme lu")
    async def read_all(user: Me):
        await store.read(user, await directory.profile_id(user))

    @app.post("/api/notifications/{notification_id}/read", tags=["Notifications"], status_code=204,
              summary="Marquer une notification comme lue")
    async def read_one(notification_id: str, user: Me):
        if not await store.read(user, await directory.profile_id(user), notification_id):
            raise HTTPException(404, "Notification not found")

    return app
