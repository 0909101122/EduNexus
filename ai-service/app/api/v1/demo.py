from fastapi import APIRouter

from app.schemas.demo import DemoRunRequest, DemoRunResponse
from app.services.demo_service import DemoService

router = APIRouter()
demo_service = DemoService()


@router.post("/run", response_model=DemoRunResponse)
async def run_demo(request: DemoRunRequest):
    """运行不依赖模型、数据库和向量库的教育 AI 小闭环。"""
    return await demo_service.run(request)
