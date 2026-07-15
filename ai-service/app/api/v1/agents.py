from fastapi import APIRouter

from app.schemas.agent import AgentRunRequest, AgentRunResponse
from app.services.agent_service import AgentService

router = APIRouter()
agent_service = AgentService()


@router.post("/teacher", response_model=AgentRunResponse)
async def run_teacher_agent(request: AgentRunRequest):
    return await agent_service.run("teacher", request)


@router.post("/parent-report", response_model=AgentRunResponse)
async def run_parent_report_agent(request: AgentRunRequest):
    return await agent_service.run("parent_report", request)


@router.post("/question-import", response_model=AgentRunResponse)
async def run_question_import_agent(request: AgentRunRequest):
    return await agent_service.run("question_import", request)
