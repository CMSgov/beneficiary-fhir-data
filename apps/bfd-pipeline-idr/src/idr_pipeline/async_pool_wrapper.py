from collections.abc import AsyncGenerator
from contextlib import asynccontextmanager
from types import TracebackType
from typing import Any, Self

import anyio
import psycopg_pool
from loguru import logger
from psycopg import AsyncConnection

from idr_pipeline.settings import SETTINGS


class AsyncPoolWrapper:
    _pool: psycopg_pool.AsyncConnectionPool
    _connection_warning: str = "Failed to acquire connection after %d seconds. Retrying..."
    _retry_wait_time_secs: int = 5

    def __init__(self, connection_string: str) -> None:
        self._pool = psycopg_pool.AsyncConnectionPool[Any](
            conninfo=connection_string,
            min_size=SETTINGS.per_batch_min_connections,
            max_size=SETTINGS.per_batch_max_connections,
            # Testing both psycopg and asyncpg by introducing a Timer for the statement that
            # acquires a connection from either library's implementation of a pool showed that
            # the majority of the time spent was actually in acquiring a connection, _not_ the
            # upsert queries themselves. We were unable to determine why this was the case, and
            # there is little to no information online about this behavior. Thus, we need to
            # increase the pool timeout or some partitions will fail to load. It does not seem to
            # matter whether we use a pool or not, either
            # TODO: Investigate pool timeout further so that this can be removed
            timeout=SETTINGS.postgres_connection_timeout,
            # Params to send to libpq
            # Attempt to prevent TLS connection errors setting better keepalive settings
            # See https://www.cybertec-postgresql.com/en/tcp-keepalive-for-a-better-postgresql-experience/
            kwargs={
                "keepalives": 1,
                "keepalives_idle": 60,
                "keepalives_interval": 5,
                "keepalives_count": 3,
            },
        )

    async def __aenter__(self) -> Self:
        await self._pool.__aenter__()
        return self

    async def __aexit__(
        self,
        exc_type: type[BaseException] | None,
        exc_val: BaseException | None,
        exc_tb: TracebackType | None,
    ) -> None:
        await self._pool.__aexit__(exc_type, exc_val, exc_tb)

    async def wait(self, timeout: float = 30.0) -> None:
        while True:
            try:
                await self._pool.wait(timeout)
                return
            except psycopg_pool.PoolTimeout:
                logger.warning(self._connection_warning, timeout)
                await anyio.sleep(self._retry_wait_time_secs)

    @asynccontextmanager
    async def connection(
        self, timeout: float | None = None
    ) -> AsyncGenerator[AsyncConnection[Any]]:

        while True:
            try:
                async with self._pool.connection(timeout) as conn:
                    yield conn
                return
            except psycopg_pool.PoolTimeout:
                logger.warning(self._connection_warning, timeout)
                await anyio.sleep(self._retry_wait_time_secs)
