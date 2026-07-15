from app.core.config import settings


def create_minio_client():
    if not settings.minio_enabled or not settings.minio_access_key or not settings.minio_secret_key:
        raise RuntimeError("MinIO integration is disabled or credentials are incomplete.")
    from minio import Minio

    return Minio(
        settings.minio_endpoint,
        access_key=settings.minio_access_key,
        secret_key=settings.minio_secret_key,
        secure=settings.minio_secure,
    )
