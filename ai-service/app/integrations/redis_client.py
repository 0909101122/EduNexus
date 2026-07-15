from app.core.config import settings


def create_redis_client():
    if not settings.redis_enabled or not settings.redis_url:
        raise RuntimeError("Redis integration is disabled or REDIS_URL is empty.")
    import redis.asyncio as redis

    return redis.from_url(settings.redis_url, decode_responses=True)
