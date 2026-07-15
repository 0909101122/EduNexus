from __future__ import annotations

from dataclasses import dataclass

from app.core.model_registry import get_model_registry


@dataclass(frozen=True)
class EmbeddingResult:
    dense_vector: list[float] | None
    sparse_vector: dict[int, float] | None
    model_ready: bool
    message: str | None = None


class EmbeddingService:
    """BGE-M3 embedding 懒加载入口。

    当前阶段不下载、不导入真实模型权重。服务只检查模型目录是否就绪，并提供稳定降级。
    后续放入权重后，在本类中接入 FlagEmbedding/BGEM3FlagModel 即可。
    """

    def __init__(self) -> None:
        self._model = None

    @property
    def model_ready(self) -> bool:
        return get_model_registry()["embedding.bge-m3"].assets_ready

    def readiness_message(self) -> str:
        spec = get_model_registry()["embedding.bge-m3"]
        if spec.assets_ready:
            return f"Embedding model assets are ready at {spec.path}, inference is not wired yet."
        return f"Embedding model assets are not ready at {spec.path}."

    async def encode(self, text: str, *, dense_enabled: bool = True, sparse_enabled: bool = True) -> EmbeddingResult:
        if not text.strip():
            return EmbeddingResult(
                dense_vector=None,
                sparse_vector=None,
                model_ready=False,
                message="Text is empty.",
            )

        if not self.model_ready:
            return EmbeddingResult(
                dense_vector=None,
                sparse_vector=None,
                model_ready=False,
                message=self.readiness_message(),
            )

        return EmbeddingResult(
            dense_vector=None if dense_enabled else None,
            sparse_vector=None if sparse_enabled else None,
            model_ready=True,
            message="Embedding model assets exist, but inference is intentionally not wired in no-model phase.",
        )
