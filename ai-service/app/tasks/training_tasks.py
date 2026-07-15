from app.tasks.celery_app import celery_app


@celery_app.task(name="model.train")
def train_model_task(payload: dict):
    return {
        "success": False,
        "message": (
            "Training worker skeleton is available, but no real trainer is wired yet. "
            "Use this task as the future Celery entry for offline training."
        ),
        "payload": payload,
    }


@celery_app.task(name="dataset.build")
def build_dataset_task(payload: dict):
    return {
        "success": False,
        "message": (
            "Dataset builder worker skeleton is available, but no ETL backend is wired yet. "
            "Use this task as the future Celery entry for dataset materialization."
        ),
        "payload": payload,
    }


@celery_app.task(name="model.evaluate")
def evaluate_model_task(payload: dict):
    return {
        "success": False,
        "message": (
            "Evaluation worker skeleton is available, but metric calculators are not wired yet."
        ),
        "payload": payload,
    }
