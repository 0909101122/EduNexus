from fastapi import APIRouter

from app.schemas.feedback import FeedbackCollectResponse, RecommendationFeedbackRequest
from app.schemas.recommendation import RecommendationRankRequest, RecommendationRankResponse
from app.services.feedback_service import FeedbackService
from app.services.recommendation_service import RecommendationService

router = APIRouter()
recommendation_service = RecommendationService()
feedback_service = FeedbackService()


@router.post("/rank", response_model=RecommendationRankResponse)
async def rank_recommendations(request: RecommendationRankRequest):
    return await recommendation_service.rank(request)


@router.post("/precompute")
async def precompute_recommendations():
    return await recommendation_service.precompute()


@router.post("/feedback", response_model=FeedbackCollectResponse)
async def collect_recommendation_feedback(request: RecommendationFeedbackRequest):
    return await feedback_service.collect_recommendation_feedback(request)
