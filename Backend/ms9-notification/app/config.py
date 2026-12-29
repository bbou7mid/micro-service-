"""Ordre de priorité : variable d'environnement, puis Config Server, puis valeur par défaut."""
import logging
import os
from dataclasses import dataclass

import httpx2

log = logging.getLogger("ms9")


@dataclass(frozen=True)
class Config:
    port: int = 8089
    mongo_uri: str = "mongodb://localhost:27017/peerlearn_notifications"
    rabbit_url: str = "amqp://guest:guest@localhost:5672/"
    rabbit_enabled: bool = False
    eureka_enabled: bool = False
    eureka_url: str = "http://localhost:8761/eureka"
    keycloak: bool = False
    issuer: str = "http://localhost:8180/realms/peerlearn"
    jwks_uri: str = "http://localhost:8180/realms/peerlearn/protocol/openid-connect/certs"
    jwt_secret: str = "peerlearn-dev-secret-key-change-in-production-2026-mt41"


def _config_server(url: str, profile: str) -> dict:
    if not url:
        return {}
    try:
        response = httpx2.get(f"{url}/notification/{profile}", timeout=5)
        response.raise_for_status()
        sources = response.json()["propertySources"]
        log.info("Configuration lue sur %s (%d fichiers)", url, len(sources))
        merged = {}
        for source in reversed(sources):  # la première source est la plus prioritaire
            merged.update(source["source"])
        return merged
    except (httpx2.HTTPError, KeyError, ValueError) as error:
        log.warning("Config Server indisponible (%s) : valeurs locales utilisées", error)
        return {}


def load_config() -> Config:
    remote = _config_server(os.getenv("CONFIG_SERVER_URL", ""), os.getenv("PROFILE", "default"))

    def get(variable, key, default):
        return os.getenv(variable) or remote.get(key) or default

    def is_true(value):
        return str(value).lower() == "true"

    base = Config()
    user, password = os.getenv("RABBIT_USER") or "guest", os.getenv("RABBIT_PASS") or "guest"
    host = get("RABBIT_HOST", "spring.rabbitmq.host", "localhost")
    return Config(
        port=int(os.getenv("SERVER_PORT") or base.port),
        mongo_uri=os.getenv("MONGO_URI") or base.mongo_uri,
        rabbit_url=f"amqp://{user}:{password}@{host}:{os.getenv('RABBIT_PORT') or 5672}/",
        rabbit_enabled=os.getenv("INTEGRATION_MODE") == "integrated",
        eureka_enabled=is_true(get("EUREKA_ENABLED", "eureka.client.enabled", "false")),
        eureka_url=get("EUREKA_URL", "eureka.client.service-url.defaultZone", base.eureka_url).rstrip("/"),
        keycloak=is_true(get("AUTH_KEYCLOAK_ENABLED", "auth.keycloak.enabled", "false")),
        issuer=get("KEYCLOAK_ISSUER_URI", "auth.keycloak.issuer-uri", base.issuer),
        jwks_uri=get("KEYCLOAK_JWK_SET_URI", "auth.keycloak.jwk-set-uri", base.jwks_uri),
        jwt_secret=os.getenv("AUTH_JWT_SECRET") or base.jwt_secret,
    )
