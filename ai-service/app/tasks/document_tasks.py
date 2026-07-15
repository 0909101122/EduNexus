from app.tasks.celery_app import celery_app


@celery_app.task(name="document.parse")
def parse_document_task(payload: dict):
    # TODO: call MineruService in a worker-safe way.
    return {"success": False, "message": "Document parse task is not implemented yet.", "payload": payload}
