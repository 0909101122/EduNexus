from __future__ import annotations

from app.schemas.feedback import (
    FeedbackCollectResponse,
    KnowledgeLinkFeedbackRequest,
    QuestionStructureFeedbackRequest,
    RecommendationFeedbackRequest,
)
from app.schemas.training import TrainingSample
from app.services.training_service import TrainingService


class FeedbackService:
    """业务反馈 -> TrainingSample 转换服务。

    这里是通用框架的关键闭环：
    - 教师修正题目结构化结果；
    - 教师确认知识点链接；
    - 学生推荐曝光/点击/作答反馈；
    都会沉淀为统一训练样本。
    """

    def __init__(self) -> None:
        self.training_service = TrainingService()

    async def collect_question_structure_feedback(
        self,
        request: QuestionStructureFeedbackRequest,
    ) -> FeedbackCollectResponse:
        source_ref = request.question_id or request.import_record_id
        sample = TrainingSample(
            tenant_id=request.tenant_id,
            task_type="question_structuring",
            sample_id=f"qs_{source_ref}" if source_ref else None,
            input={
                "markdown": request.source_markdown,
                "mineru_json": request.source_mineru_json,
            },
            expected_output=self._model_dump(request.corrected_output),
            model_output=self._model_dump(request.model_output),
            human_feedback={
                "reviewer_id": request.reviewer_id,
                "accepted": request.accepted,
            },
            quality_score=request.quality_score,
            metadata={
                **request.metadata,
                "source_type": "question_structure_feedback",
                "source_ref": source_ref,
                "import_record_id": request.import_record_id,
                "question_id": request.question_id,
            },
        )
        response = await self.training_service.collect_sample(sample)
        return FeedbackCollectResponse(
            success=response.success,
            message=response.message,
            sample_id=response.sample_id,
            task_type="question_structuring",
            persisted=response.persisted,
        )

    async def collect_knowledge_link_feedback(
        self,
        request: KnowledgeLinkFeedbackRequest,
    ) -> FeedbackCollectResponse:
        sample = TrainingSample(
            tenant_id=request.tenant_id,
            task_type="knowledge_linking",
            sample_id=f"kl_{request.question_id}" if request.question_id else None,
            input={
                "question_id": request.question_id,
                "question_content": request.question_content,
                "subject": request.subject,
                "grade": request.grade,
                "exam_type": request.exam_type,
            },
            expected_output={
                "knowledge_points": [self._model_dump(item) for item in request.corrected_knowledge_points],
            },
            model_output={
                "candidates": [self._model_dump(item) for item in request.model_candidates],
            },
            human_feedback={
                "reviewer_id": request.reviewer_id,
                "accepted": request.accepted,
            },
            quality_score=request.quality_score,
            metadata={
                **request.metadata,
                "source_type": "knowledge_link_feedback",
                "source_ref": request.question_id,
            },
        )
        response = await self.training_service.collect_sample(sample)
        return FeedbackCollectResponse(
            success=response.success,
            message=response.message,
            sample_id=response.sample_id,
            task_type="knowledge_linking",
            persisted=response.persisted,
        )

    async def collect_recommendation_feedback(
        self,
        request: RecommendationFeedbackRequest,
    ) -> FeedbackCollectResponse:
        source_ref = request.session_id or request.answered_question_id or request.selected_question_id
        sample = TrainingSample(
            tenant_id=request.tenant_id,
            task_type="recommendation_ranking",
            sample_id=f"rr_{source_ref}" if source_ref else None,
            input={
                "student_id": request.student_id,
                "subject": request.subject,
                "grade": request.grade,
                "shown_question_ids": request.shown_question_ids,
                "ranked_question_ids": request.ranked_question_ids,
                "mastery_snapshot": request.mastery_snapshot,
                "context": request.context,
            },
            expected_output={
                "selected_question_id": request.selected_question_id,
                "answered_question_id": request.answered_question_id,
                "is_correct": request.is_correct,
                "answer_duration_seconds": request.answer_duration_seconds,
            },
            model_output={
                "ranked_question_ids": request.ranked_question_ids,
            },
            human_feedback=None,
            quality_score=request.quality_score,
            metadata={
                **request.metadata,
                "source_type": "recommendation_feedback",
                "source_ref": source_ref,
                "session_id": request.session_id,
            },
        )
        response = await self.training_service.collect_sample(sample)
        return FeedbackCollectResponse(
            success=response.success,
            message=response.message,
            sample_id=response.sample_id,
            task_type="recommendation_ranking",
            persisted=response.persisted,
        )

    def _model_dump(self, value):
        if value is None:
            return None
        if hasattr(value, "model_dump"):
            return value.model_dump()
        if isinstance(value, dict):
            return value
        return {"value": value}
