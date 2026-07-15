from fastapi import APIRouter

from app.schemas.common import JobStatusResponse
from app.services.job_service import JobService

router = APIRouter()
job_service = JobService()


@router.get("/{job_id}", response_model=JobStatusResponse)
async def get_job_status(job_id: str):
    return await job_service.get_status(job_id)
