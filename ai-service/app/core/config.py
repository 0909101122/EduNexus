from functools import lru_cache

from pydantic import Field
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore",
    )

    app_name: str = "EduNexus AI Service"
    app_version: str = "0.2.0"
    app_env: str = "local"
    app_host: str = "0.0.0.0"
    app_port: int = 8000
    app_debug: bool = True
    api_v1_prefix: str = "/api/v1"
    enable_docs: bool = True
    log_level: str = "INFO"
    cors_origins: str = "*"
    request_id_header: str = "X-Request-ID"
    ai_service_token: str | None = None

    llm_provider: str | None = None
    llm_base_url: str | None = None
    llm_api_key: str | None = None
    llm_model: str | None = None
    llm_temperature: float = 0.2
    llm_timeout_seconds: int = 60

    postgres_enabled: bool = False
    postgres_dsn: str | None = Field(default=None)
    redis_enabled: bool = False
    redis_url: str | None = None

    neo4j_enabled: bool = False
    neo4j_uri: str = "bolt://localhost:7687"
    neo4j_username: str = "neo4j"
    neo4j_password: str | None = None

    milvus_enabled: bool = False
    milvus_host: str = "localhost"
    milvus_port: int = 19531
    milvus_db: str = "default"

    minio_enabled: bool = False
    minio_endpoint: str = "localhost:9000"
    minio_access_key: str | None = None
    minio_secret_key: str | None = None
    minio_secure: bool = False

    mineru_mode: str = "external"
    mineru_base_url: str | None = None
    mineru_api_key: str | None = None
    mineru_public_url: str | None = None
    mineru_callback_url: str | None = None
    mineru_timeout_seconds: int = 120

    embedding_model_name: str = "BAAI/bge-m3"
    embedding_model_path: str = "app/models/embedding/bge-m3"
    reranker_model_name: str = "BAAI/bge-reranker-v2-m3"
    reranker_model_path: str = "app/models/reranker/bge-reranker-v2-m3"
    intent_model_name: str | None = None
    intent_model_path: str = "app/models/intent_classifier/TBD"
    model_device: str = "auto"
    local_model_assets_required: bool = True

    milvus_question_collection: str = "question_vectors"
    milvus_knowledge_collection: str = "knowledge_vectors"
    milvus_document_collection: str = "document_chunks"
    dense_vector_dim: int = 1024
    vector_search_mode: str = "hybrid"
    vector_dense_weight: float = 0.65
    vector_sparse_weight: float = 0.35
    vector_candidate_k: int = 50
    vector_top_k: int = 10
    vector_rerank_enabled: bool = True

    enable_web_search: bool = False
    enable_llm: bool = False
    ai_training_persistence_enabled: bool = False

    @property
    def cors_origin_list(self) -> list[str]:
        values = [item.strip() for item in self.cors_origins.split(",") if item.strip()]
        return values or ["*"]


@lru_cache
def get_settings() -> Settings:
    return Settings()


settings = get_settings()
