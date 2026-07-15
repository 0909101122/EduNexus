from app.tasks.celery_app import celery_app


@celery_app.task(name="vector.index")
def index_vector_task(payload: dict):
    # TODO: generate embeddings and upsert Milvus.
    return {"success": False, "message": "Vector index task is not implemented yet.", "payload": payload}
