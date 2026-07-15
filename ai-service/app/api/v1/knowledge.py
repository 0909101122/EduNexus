from fastapi import APIRouter

from app.schemas.feedback import FeedbackCollectResponse, KnowledgeLinkFeedbackRequest
from app.schemas.knowledge import KnowledgeLinkRequest, KnowledgeLinkResponse
from app.services.feedback_service import FeedbackService
from app.services.knowledge_link_service import KnowledgeLinkService

router = APIRouter()
knowledge_link_service = KnowledgeLinkService()
feedback_service = FeedbackService()


@router.post("/link", response_model=KnowledgeLinkResponse)
async def link_knowledge(request: KnowledgeLinkRequest):
    return await knowledge_link_service.link(request)


@router.post("/link/feedback", response_model=FeedbackCollectResponse)
async def collect_knowledge_link_feedback(request: KnowledgeLinkFeedbackRequest):
    return await feedback_service.collect_knowledge_link_feedback(request)
