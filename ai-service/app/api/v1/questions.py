from fastapi import APIRouter

from app.schemas.feedback import FeedbackCollectResponse, QuestionStructureFeedbackRequest
from app.schemas.question import QuestionStructureRequest, QuestionStructureResponse
from app.services.feedback_service import FeedbackService
from app.services.question_parse_service import QuestionParseService

router = APIRouter()
question_parse_service = QuestionParseService()
feedback_service = FeedbackService()


@router.post("/structure", response_model=QuestionStructureResponse)
async def structure_question(request: QuestionStructureRequest):
    return await question_parse_service.structure(request)


@router.post("/structure/feedback", response_model=FeedbackCollectResponse)
async def collect_question_structure_feedback(request: QuestionStructureFeedbackRequest):
    return await feedback_service.collect_question_structure_feedback(request)
