from app.schemas.common import JobStatusResponse


class JobService:
    """异步任务状态服务骨架。

    后续接 Redis/Celery backend。当前返回稳定的 NOT_FOUND，避免接口层散落占位逻辑。
    """

    async def get_status(self, job_id: str) -> JobStatusResponse:
        return JobStatusResponse(
            job_id=job_id,
            status="NOT_FOUND",
            message="Job status backend is not wired yet. Redis/Celery integration is planned.",
            result=None,
        )
