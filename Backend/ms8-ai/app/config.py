"""Ordre de priorité : variable d'environnement, puis Config Server, puis valeur par défaut."""
import logging
import os
from dataclasses import dataclass

import httpx2

log = logging.getLogger("ms8")


@dataclass(frozen=True)
class Config:
    api_key: str = ""  # vide : l'assistant répond sans IA
    base_url: str = "https://generativelanguage.googleapis.com/v1beta/openai"
    # si le premier est surchargé ou à sa limite, le suivant répond
    models: tuple[str, ...] = ("gemini-3.5-flash-lite", "gemini-3.1-flash-lite", "gemini-3.6-flash")
    port: int = 8088
    eureka_enabled: bool = False
    eureka_url: str = "http://localhost:8761/eureka"
    keycloak: bool = False
    issuer: str = "http://localhost:8180/realms/peerlearn"
    jwks_uri: str = "http://localhost:8180/realms/peerlearn/protocol/openid-connect/certs"
    jwt_secret: str = "peerlearn-dev-secret-key-change-in-production-2026-mt41"
    per_minute: int = 6  # l'offre gratuite a une limite, partagée par tous les utilisateurs
    per_day: int = 60


def _config_server(url: str, profile: str) -> dict:
    if not url:
        return {}
    try:
        response = httpx2.get(f"{url}/ai/{profile}", timeout=5)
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
    return Config(
        api_key=os.getenv("GEMINI_API_KEY", "").strip(),
        base_url=get("AI_BASE_URL", "ai.base-url", base.base_url).rstrip("/"),
        models=tuple(m.strip() for m in get("AI_MODELS", "ai.models", ",".join(base.models)).split(",") if m.strip()),
        port=int(os.getenv("SERVER_PORT") or base.port),
        eureka_enabled=is_true(get("EUREKA_ENABLED", "eureka.client.enabled", "false")),
        eureka_url=get("EUREKA_URL", "eureka.client.service-url.defaultZone", base.eureka_url).rstrip("/"),
        keycloak=is_true(get("AUTH_KEYCLOAK_ENABLED", "auth.keycloak.enabled", "false")),
        issuer=get("KEYCLOAK_ISSUER_URI", "auth.keycloak.issuer-uri", base.issuer),
        jwks_uri=get("KEYCLOAK_JWK_SET_URI", "auth.keycloak.jwk-set-uri", base.jwks_uri),
        jwt_secret=os.getenv("AUTH_JWT_SECRET") or base.jwt_secret,
        per_minute=int(get("AI_PER_MINUTE", "ai.questions-per-minute", base.per_minute)),
        per_day=int(get("AI_PER_DAY", "ai.questions-per-day", base.per_day)),
    )
