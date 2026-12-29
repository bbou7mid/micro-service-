"""Client Eureka : inscription, signal de vie toutes les 30 s, départ, et adresse des autres services."""
import asyncio
import itertools
import logging
import socket
import time

import httpx2

log = logging.getLogger("ms9")
HEARTBEAT = 30


class Eureka:
    def __init__(self, url: str, enabled: bool, port: int, http: httpx2.AsyncClient):
        self.url, self.enabled, self.port, self.http = url, enabled, port, http
        self.registered = False
        self.task = None
        self.cache = {}
        self.turn = itertools.count()
        host = socket.gethostname()
        self.instance_id = f"{host}:notification:{port}"
        try:
            self.ip = socket.gethostbyname(host)
        except OSError:
            self.ip = "127.0.0.1"

    async def _request(self, method, path, **options):
        return await self.http.request(
            method, f"{self.url}{path}", headers={"Accept": "application/json"}, timeout=3, **options)

    async def _register(self):
        root = f"http://{self.ip}:{self.port}"
        response = await self._request("POST", "/apps/NOTIFICATION", json={"instance": {
            "instanceId": self.instance_id, "hostName": self.ip, "ipAddr": self.ip, "app": "NOTIFICATION", "status": "UP",
            "vipAddress": "notification", "secureVipAddress": "notification",
            "port": {"$": self.port, "@enabled": "true"}, "securePort": {"$": 443, "@enabled": "false"},
            "homePageUrl": f"{root}/", "statusPageUrl": f"{root}/actuator/info",
            "healthCheckUrl": f"{root}/actuator/health",
            "dataCenterInfo": {
                "@class": "com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo", "name": "MyOwn"},
            "leaseInfo": {"renewalIntervalInSecs": HEARTBEAT, "durationInSecs": 90},
            "metadata": {"language": "python"},
        }})
        response.raise_for_status()
        log.info("Inscrit dans Eureka : %s", self.instance_id)

    async def _beat(self):
        while True:
            try:
                if self.registered:  # 404 : Eureka a redémarré, il faut se réinscrire
                    self.registered = (await self._request("PUT", f"/apps/NOTIFICATION/{self.instance_id}")).is_success
                if not self.registered:
                    await self._register()
                    self.registered = True
            except httpx2.HTTPError as error:
                self.registered = False
                log.warning("Eureka indisponible, nouvel essai bientôt : %r", error)
            await asyncio.sleep(HEARTBEAT if self.registered else 5)

    def start(self):
        if self.enabled:
            self.task = asyncio.create_task(self._beat())

    async def stop(self):
        if self.task:
            self.task.cancel()
        if self.registered:
            try:
                await self._request("DELETE", f"/apps/NOTIFICATION/{self.instance_id}")
            except httpx2.HTTPError:
                pass

    async def resolve(self, service: str) -> str:
        """Adresse d'un service ; chaque exemplaire est utilisé à son tour."""
        known = self.cache.get(service)
        if not known or time.monotonic() - known[0] > HEARTBEAT:
            try:
                response = await self._request("GET", f"/apps/{service.upper()}")
                response.raise_for_status()
                instances = response.json()["application"]["instance"]
                instances = instances if isinstance(instances, list) else [instances]
                known = (time.monotonic(), [
                    f"http://{i['ipAddr']}:{i['port']['$']}" for i in instances if i["status"] == "UP"])
                self.cache[service] = known
            except httpx2.HTTPError:
                if not known:  # sinon on garde la dernière adresse connue
                    raise
        if not known[1]:
            raise httpx2.ConnectError(f"No instance of {service}")
        return known[1][next(self.turn) % len(known[1])]
