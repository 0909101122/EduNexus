from app.schemas.demo import DemoKnowledgeLinkResult, DemoRunRequest, DemoRunResponse
from app.schemas.knowledge import KnowledgeLinkRequest
from app.schemas.question import QuestionStructureRequest
from app.schemas.recommendation import RecommendationCandidateFeatures, RecommendationRankRequest
from app.services.knowledge_link_service import KnowledgeLinkService
from app.services.question_parse_service import QuestionParseService
from app.services.recommendation_service import RecommendationService
from app.services.report_service import ReportService


class DemoService:
    """无模型依赖的教育 AI 业务闭环。

    该服务只生成可供业务后端确认和落库的结果，不直接修改 PostgreSQL、Neo4j 或 Milvus。
    """

    def __init__(self) -> None:
        self.question_service = QuestionParseService()
        self.knowledge_service = KnowledgeLinkService()
        self.recommendation_service = RecommendationService()
        self.report_service = ReportService()

    async def run(self, request: DemoRunRequest) -> DemoRunResponse:
        structure = await self.question_service.structure(
            QuestionStructureRequest(
                tenant_id=request.tenant_id,
                grade=request.grade,
                subject=request.subject,
                exam_type=request.exam_type,
                markdown=request.markdown,
                mineru_json=request.mineru_json,
                knowledge_candidates=[item.model_dump() for item in request.knowledge_candidates],
            )
        )
        if not structure.success:
            return DemoRunResponse(
                success=False,
                message=structure.message,
                question_structure=structure,
                manual_review_required=True,
            )

        knowledge_links: list[DemoKnowledgeLinkResult] = []
        for question in structure.questions:
            result = await self.knowledge_service.link(
                KnowledgeLinkRequest(
                    tenant_id=request.tenant_id,
                    question_content=question.question_content,
                    subject=request.subject,
                    grade=request.grade,
                    exam_type=request.exam_type,
                    knowledge_candidates=request.knowledge_candidates,
                )
            )
            knowledge_links.append(
                DemoKnowledgeLinkResult(
                    source_index=question.source_index or len(knowledge_links) + 1,
                    question_content=question.question_content,
                    result=result,
                )
            )

        candidate_ids, candidate_features = self._build_recommendation_candidates(request, structure, knowledge_links)
        recommendation = await self.recommendation_service.rank(
            RecommendationRankRequest(
                tenant_id=request.tenant_id,
                student_id=request.student_id,
                subject=request.subject,
                grade=request.grade,
                candidate_question_ids=candidate_ids,
                candidate_features=candidate_features,
                context={"student_profile": request.student_profile},
            )
        ) if candidate_ids else None

        report_context = self._build_report_context(request, knowledge_links, recommendation)
        teacher_report = await self.report_service.generate("teacher", report_context)
        parent_report = await self.report_service.generate("parent", report_context)
        manual_review_required = any(item.needs_review for item in structure.questions) or any(
            item.result.requires_manual_review for item in knowledge_links
        )

        return DemoRunResponse(
            success=True,
            message="Rule-based demo flow completed. The persistence payload can be submitted to the Java backend after teacher confirmation.",
            processing_mode="rule_demo",
            question_structure=structure,
            knowledge_links=knowledge_links,
            recommendation=recommendation,
            teacher_report=teacher_report,
            parent_report=parent_report,
            persistence_payload=self._build_persistence_payload(request, structure, knowledge_links),
            manual_review_required=manual_review_required,
        )

    def _build_recommendation_candidates(self, request, structure, knowledge_links):
        if request.recommendation_candidates:
            return (
                [item.question_id for item in request.recommendation_candidates],
                {item.question_id: item.features for item in request.recommendation_candidates},
            )

        candidate_ids: list[str] = []
        features: dict[str, RecommendationCandidateFeatures] = {}
        for question, link in zip(structure.questions, knowledge_links):
            question_id = f"demo-question-{question.source_index or len(candidate_ids) + 1}"
            point_ids = [item.knowledge_point_id for item in link.result.candidates[:3]]
            candidate_ids.append(question_id)
            features[question_id] = RecommendationCandidateFeatures(
                knowledge_point_ids=point_ids,
                difficulty_level=question.difficulty_level,
                similarity=0.7,
                prerequisite_ready=0.8,
                estimated_duration_seconds=question.estimated_duration_seconds,
            )
        return candidate_ids, features

    def _build_report_context(self, request, knowledge_links, recommendation):
        weak_names: list[str] = []
        for link in knowledge_links:
            if link.result.candidates:
                name = link.result.candidates[0].name
                if name not in weak_names:
                    weak_names.append(name)
        context = dict(request.student_profile)
        context.update(
            {
                "student_id": request.student_id,
                "subject": request.subject,
                "grade": request.grade,
                "weak_knowledge_points": context.get("weak_knowledge_points", weak_names),
                "recommended_question_ids": recommendation.ranked_question_ids if recommendation else [],
            }
        )
        return context

    def _build_persistence_payload(self, request, structure, knowledge_links):
        links_by_index = {item.source_index: item.result for item in knowledge_links}
        questions = []
        for question in structure.questions:
            payload = question.model_dump(exclude={"raw"})
            link = links_by_index.get(question.source_index or 0)
            payload["knowledge_points"] = [item.model_dump() for item in link.candidates] if link else []
            questions.append(payload)
        return {
            "tenant_id": request.tenant_id,
            "subject": request.subject,
            "grade": request.grade,
            "exam_type": request.exam_type,
            "questions": questions,
            "write_policy": "confirm_before_persist",
        }
