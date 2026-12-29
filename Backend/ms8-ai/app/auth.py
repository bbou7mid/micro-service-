"""Vérifie la signature du jeton (Keycloak RS256, ou clé partagée HS256) et en lit l'utilisateur."""
import asyncio
from dataclasses import dataclass

import jwt
from fastapi import HTTPException

ROLES = ("ADMIN", "TEACHER", "STUDENT")


@dataclass(frozen=True)
class User:
    id: int
    role: str
    authorization: str  # transmis aux autres services : l'assistant n'a pas plus de droits que l'utilisateur


def _role(claims: dict) -> str | None:
    if isinstance(claims.get("role"), str):
        return claims["role"].upper()
    roles = [str(r).upper() for r in (claims.get("realm_access") or {}).get("roles", [])]
    return next((role for role in ROLES if role in roles), None)


class Authenticator:
    def __init__(self, config):
        self.config = config
        self.jwks = jwt.PyJWKClient(config.jwks_uri, timeout=3) if config.keycloak else None

    def _decode(self, token: str) -> dict:
        options = {"require": ["exp"], "verify_aud": False}
        if self.jwks:
            key = self.jwks.get_signing_key_from_jwt(token).key
            return jwt.decode(token, key, algorithms=["RS256"], issuer=self.config.issuer, leeway=60, options=options)
        return jwt.decode(token, self.config.jwt_secret, algorithms=["HS256"], leeway=60, options=options)

    async def __call__(self, authorization: str | None) -> User:
        scheme, _, token = (authorization or "").partition(" ")
        if scheme.lower() != "bearer" or not token.strip():
            raise HTTPException(401, "Authentication required", {"WWW-Authenticate": "Bearer"})
        try:
            claims = await asyncio.to_thread(self._decode, token.strip())
        except jwt.PyJWKClientConnectionError as error:  # Keycloak arrêté : ce n'est pas la faute du jeton
            raise HTTPException(503, "Authentication service is unavailable") from error
        except jwt.PyJWTError as error:
            raise HTTPException(401, "Invalid token", {"WWW-Authenticate": "Bearer"}) from error
        account, role = claims.get("accountId"), _role(claims)
        if type(account) is not int or role not in ROLES:
            raise HTTPException(403, "The token carries no PeerLearn account")
        return User(account, role, f"Bearer {token.strip()}")
