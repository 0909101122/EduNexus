from __future__ import annotations

from dataclasses import asdict
from typing import Any

from app.core.config import settings
from app.core.vector_collections import VectorCollectionPlan, get_vector_collection_plans


class MilvusUnavailableError(RuntimeError):
    pass


def _import_pymilvus():
    try:
        from pymilvus import Collection, CollectionSchema, DataType, FieldSchema, connections, utility

        return {
            "Collection": Collection,
            "CollectionSchema": CollectionSchema,
            "DataType": DataType,
            "FieldSchema": FieldSchema,
            "connections": connections,
            "utility": utility,
        }
    except Exception as exc:  # pragma: no cover - depends on optional runtime dependency
        raise MilvusUnavailableError(f"pymilvus is not available: {exc}") from exc


def connect_milvus(alias: str = "default"):
    pymilvus = _import_pymilvus()
    return pymilvus["connections"].connect(
        alias=alias,
        host=settings.milvus_host,
        port=str(settings.milvus_port),
        db_name=settings.milvus_db,
    )


class MilvusVectorStore:
    """Milvus collection 管理与向量读写骨架。

    真实模型未导入时仍可以初始化 collection；upsert/search 由上层根据 embedding 是否就绪决定是否执行。
    """

    def __init__(self, alias: str = "default") -> None:
        self.alias = alias

    def init_collections(self) -> dict[str, dict[str, Any]]:
        result: dict[str, dict[str, Any]] = {}
        try:
            connect_milvus(self.alias)
            for key, plan in get_vector_collection_plans().items():
                result[key] = self._ensure_collection(plan)
        except MilvusUnavailableError as exc:
            for key, plan in get_vector_collection_plans().items():
                result[key] = {
                    "success": False,
                    "message": str(exc),
                    "plan": asdict(plan),
                }
        except Exception as exc:  # pragma: no cover - depends on external Milvus
            for key, plan in get_vector_collection_plans().items():
                result[key] = {
                    "success": False,
                    "message": f"Milvus connection/init failed: {exc}",
                    "plan": asdict(plan),
                }
        return result

    def upsert(
        self,
        *,
        collection_name: str,
        vector_id: str,
        tenant_id: str | None,
        object_id: str,
        object_type: str,
        text: str,
        dense_vector: list[float] | None,
        sparse_vector: dict[int, float] | None,
        metadata: dict[str, Any],
    ) -> dict[str, Any]:
        if dense_vector is None and sparse_vector is None:
            return {
                "success": False,
                "message": "No dense or sparse vector provided.",
            }

        try:
            pymilvus = _import_pymilvus()
            connect_milvus(self.alias)
            collection = pymilvus["Collection"](collection_name, using=self.alias)
            collection.upsert(
                [
                    {
                        "id": vector_id,
                        "tenant_id": tenant_id or "",
                        "object_id": object_id,
                        "object_type": object_type,
                        "text": text,
                        "dense_vector": dense_vector,
                        "sparse_vector": sparse_vector,
                        "metadata": metadata,
                    }
                ]
            )
            collection.flush()
            return {"success": True, "message": "Vector upserted."}
        except Exception as exc:  # pragma: no cover - depends on external Milvus
            return {"success": False, "message": f"Milvus upsert failed: {exc}"}

    def search(self, *_args, **_kwargs) -> dict[str, Any]:
        return {
            "success": False,
            "message": "Milvus hybrid search code path is reserved; enable it after embedding inference is wired.",
            "results": [],
        }

    def _ensure_collection(self, plan: VectorCollectionPlan) -> dict[str, Any]:
        pymilvus = _import_pymilvus()
        Collection = pymilvus["Collection"]
        CollectionSchema = pymilvus["CollectionSchema"]
        DataType = pymilvus["DataType"]
        FieldSchema = pymilvus["FieldSchema"]
        utility = pymilvus["utility"]

        if not utility.has_collection(plan.name, using=self.alias):
            fields = [
                FieldSchema(name=plan.primary_key, dtype=DataType.VARCHAR, is_primary=True, max_length=128),
                FieldSchema(name=plan.tenant_field, dtype=DataType.VARCHAR, max_length=64),
                FieldSchema(name="object_id", dtype=DataType.VARCHAR, max_length=128),
                FieldSchema(name="object_type", dtype=DataType.VARCHAR, max_length=64),
                FieldSchema(name="text", dtype=DataType.VARCHAR, max_length=8192),
                FieldSchema(name=plan.dense_field, dtype=DataType.FLOAT_VECTOR, dim=plan.dense_dim),
                FieldSchema(name=plan.sparse_field, dtype=DataType.SPARSE_FLOAT_VECTOR),
                FieldSchema(name=plan.metadata_field, dtype=DataType.JSON),
            ]
            schema = CollectionSchema(
                fields=fields,
                description=f"Business Integration {plan.object_type} hybrid vector collection",
                enable_dynamic_field=False,
            )
            collection = Collection(name=plan.name, schema=schema, using=self.alias)
        else:
            collection = Collection(name=plan.name, using=self.alias)

        self._ensure_indexes(collection, plan)
        collection.load()
        return {
            "success": True,
            "message": "Collection ready.",
            "name": plan.name,
            "object_type": plan.object_type,
            "dense_dim": plan.dense_dim,
            "sparse_enabled": plan.sparse_enabled,
        }

    def _ensure_indexes(self, collection, plan: VectorCollectionPlan) -> None:
        indexed_fields = {index.field_name for index in collection.indexes}
        if plan.dense_field not in indexed_fields:
            collection.create_index(
                field_name=plan.dense_field,
                index_params={
                    "index_type": "HNSW",
                    "metric_type": "COSINE",
                    "params": {"M": 16, "efConstruction": 200},
                },
            )
        if plan.sparse_enabled and plan.sparse_field not in indexed_fields:
            collection.create_index(
                field_name=plan.sparse_field,
                index_params={
                    "index_type": "SPARSE_INVERTED_INDEX",
                    "metric_type": "IP",
                    "params": {"drop_ratio_build": 0.2},
                },
            )
