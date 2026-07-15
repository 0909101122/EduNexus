from typing import Any

from app.core.config import settings


def get_component_configuration() -> dict[str, dict[str, Any]]:
    components = {
        "postgres": _component(settings.postgres_enabled, bool(settings.postgres_dsn)),
        "redis": _component(settings.redis_enabled, bool(settings.redis_url)),
        "neo4j": _component(
            settings.neo4j_enabled,
            bool(settings.neo4j_uri and settings.neo4j_username and settings.neo4j_password),
        ),
        "milvus": _component(settings.milvus_enabled, bool(settings.milvus_host and settings.milvus_port)),
        "minio": _component(
            settings.minio_enabled,
            bool(settings.minio_endpoint and settings.minio_access_key and settings.minio_secret_key),
        ),
        "llm": _component(
            settings.enable_llm,
            bool(settings.llm_base_url and settings.llm_api_key and settings.llm_model),
        ),
        "mineru": _component(bool(settings.mineru_base_url), bool(settings.mineru_base_url)),
    }
    return components


def is_ready() -> bool:
    return all(item["status"] != "misconfigured" for item in get_component_configuration().values())


def _component(enabled: bool, configured: bool) -> dict[str, Any]:
    if not enabled:
        return {"enabled": False, "configured": False, "status": "disabled"}
    return {
        "enabled": True,
        "configured": configured,
        "status": "configured" if configured else "misconfigured",
    }
