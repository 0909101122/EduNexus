from app.core.config import settings

_engine = None
_session_factory = None


def get_engine():
    global _engine, _session_factory
    if not settings.postgres_enabled or not settings.postgres_dsn:
        raise RuntimeError("PostgreSQL integration is disabled or POSTGRES_DSN is empty.")
    if _engine is None:
        from sqlalchemy.ext.asyncio import async_sessionmaker, create_async_engine

        _engine = create_async_engine(settings.postgres_dsn, pool_pre_ping=True)
        _session_factory = async_sessionmaker(_engine, expire_on_commit=False)
    return _engine


async def get_async_session():
    get_engine()
    async with _session_factory() as session:
        yield session
