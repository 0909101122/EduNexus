from __future__ import annotations

from dataclasses import dataclass
from pathlib import Path

from app.core.config import settings

APP_ROOT = Path(__file__).resolve().parents[2]


MODEL_ASSET_FILENAMES = {
    "config.json",
    "model.safetensors",
    "pytorch_model.bin",
    "tokenizer.json",
    "sentencepiece.bpe.model",
    "modules.json",
}


@dataclass(frozen=True)
class ModelSpec:
    """本地模型目录约定。

    这里不加载模型，只描述模型放在哪里、用途是什么、未来由哪个服务懒加载。
    """

    key: str
    category: str
    path: str
    base_model: str | None
    purpose: str
    required_for_online_path: bool = False

    @property
    def absolute_path(self) -> Path:
        model_path = Path(self.path)
        return model_path.resolve() if model_path.is_absolute() else (APP_ROOT / model_path).resolve()

    @property
    def assets_ready(self) -> bool:
        model_dir = self.absolute_path
        if not model_dir.exists() or not model_dir.is_dir():
            return False
        return any((model_dir / filename).exists() for filename in MODEL_ASSET_FILENAMES)


def get_model_registry() -> dict[str, ModelSpec]:
    return {
        "embedding.bge-m3": ModelSpec(
            key="embedding.bge-m3",
            category="embedding",
            path=settings.embedding_model_path,
            base_model=settings.embedding_model_name,
            purpose="题目、知识点、文档切片的 dense + sparse 双向量生成",
            required_for_online_path=False,
        ),
        "reranker.bge-reranker": ModelSpec(
            key="reranker.bge-reranker",
            category="reranker",
            path=settings.reranker_model_path,
            base_model=settings.reranker_model_name,
            purpose="RAG、相似题、知识点候选召回后的精排",
            required_for_online_path=False,
        ),
        "intent.classifier": ModelSpec(
            key="intent.classifier",
            category="intent_classifier",
            path=settings.intent_model_path,
            base_model=settings.intent_model_name,
            purpose="轻量意图分类，减少低价值 LLM 调用",
            required_for_online_path=True,
        ),
        "question.structurer": ModelSpec(
            key="question.structurer",
            category="question_structurer",
            path="app/models/question_structurer/TBD",
            base_model=None,
            purpose="将 MinerU markdown/json 结构化为标准题目 JSON",
            required_for_online_path=False,
        ),
        "knowledge.linker": ModelSpec(
            key="knowledge.linker",
            category="knowledge_linker",
            path="app/models/knowledge_linker/TBD",
            base_model=None,
            purpose="题目到知识点的多分类/多标签链接模型",
            required_for_online_path=False,
        ),
        "recommender": ModelSpec(
            key="recommender",
            category="recommender",
            path="app/models/recommender/TBD",
            base_model=None,
            purpose="学生练习候选题低延迟重排模型",
            required_for_online_path=True,
        ),
    }


def get_model_readiness() -> dict[str, dict[str, object]]:
    return {
        key: {
            "category": spec.category,
            "path": spec.path,
            "base_model": spec.base_model,
            "purpose": spec.purpose,
            "assets_ready": spec.assets_ready,
            "required_for_online_path": spec.required_for_online_path,
        }
        for key, spec in get_model_registry().items()
    }
