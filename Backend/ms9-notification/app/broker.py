"""Lit les événements de RabbitMQ. La connexion est refaite toute seule après une panne."""
import asyncio
import json
import logging

import aio_pika
from pymongo.errors import PyMongoError

from .events import HANDLERS, notifications_for

log = logging.getLogger("ms9")
EXCHANGE = "peerlearn.events"
QUEUE = "notification.events"


class Broker:
    def __init__(self, url: str, store, counter):
        self.url, self.store, self.counter = url, store, counter
        self.connection = None
        self.task = None

    async def handle(self, message):
        kind = message.routing_key
        try:
            notifications = notifications_for(kind, json.loads(message.body))
        except (KeyError, TypeError, ValueError) as error:
            log.warning("%s illisible, ignoré : %r", kind, error)
            return await message.reject(requeue=False)
        try:
            added = await self.store.add(notifications)
        except PyMongoError as error:  # base arrêtée : le message retourne dans la file
            log.warning("%s non enregistré, nouvel essai bientôt : %s", kind, type(error).__name__)
            await asyncio.sleep(3)
            return await message.nack(requeue=True)
        self.counter(kind, added)
        await message.ack()

    async def _connect(self):
        while True:
            try:
                self.connection = await aio_pika.connect_robust(self.url, timeout=5)
                channel = await self.connection.channel()
                await channel.set_qos(prefetch_count=10)
                exchange = await channel.declare_exchange(EXCHANGE, aio_pika.ExchangeType.TOPIC, durable=True)
                queue = await channel.declare_queue(QUEUE, durable=True)
                for kind in HANDLERS:
                    await queue.bind(exchange, kind)
                await queue.consume(self.handle)
                log.info("Connecté à RabbitMQ : %s", ", ".join(HANDLERS))
                return
            except (aio_pika.exceptions.AMQPError, OSError, TimeoutError) as error:
                log.warning("RabbitMQ indisponible, nouvel essai bientôt : %r", error)
                if self.connection:
                    await self.connection.close()
                await asyncio.sleep(3)

    def start(self):
        self.task = asyncio.create_task(self._connect())

    async def stop(self):
        if self.task:
            self.task.cancel()
        if self.connection:
            await self.connection.close()
