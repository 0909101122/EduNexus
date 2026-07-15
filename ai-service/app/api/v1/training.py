from fastapi import APIRouter

from app.schemas.training import (
    DatasetBuildRequest,
    DatasetBuildResponse,
    EvaluationRequest,
    EvaluationResult,
    TrainJobRequest,
    TrainJobResponse,
    TrainingSample,
    TrainingSampleResponse,
)
from app.services.training_service import TrainingService

router = APIRouter()
training_service = TrainingService()


@router.get("/plan")
async def get_training_plan():
    return await training_service.get_training_plan()


@router.post("/samples", response_model=TrainingSampleResponse)
async def collect_training_sample(request: TrainingSample):
    return await training_service.collect_sample(request)


@router.post("/datasets/build", response_model=DatasetBuildResponse)
async def build_dataset(request: DatasetBuildRequest):
    return await training_service.build_dataset(request)


@router.post("/jobs", response_model=TrainJobResponse)
async def create_train_job(request: TrainJobRequest):
    return await training_service.create_train_job(request)


@router.post("/evaluations", response_model=EvaluationResult)
async def create_evaluation(request: EvaluationRequest):
    return await training_service.evaluate(request)
