from app.schemas.recommendation import RecommendationRankRequest, RecommendationRankResponse


class RecommendationService:
    """低延迟推荐重排服务骨架。

    学生连续刷题链路不能强依赖大模型。当前先返回稳定的候选顺序和 fallback 标记；
    后续可替换为 LightGBM/XGBoost/LTR/Bandit/知识追踪模型。
    """

    async def rank(self, request: RecommendationRankRequest) -> RecommendationRankResponse:
        if not request.candidate_question_ids:
            return RecommendationRankResponse(
                success=False,
                message="candidate_question_ids is empty.",
                ranked_question_ids=[],
                scores={},
                fallback_required=True,
            )

        student_profile = request.context.get("student_profile", request.context)
        raw_target_difficulty = student_profile.get("target_difficulty", 3)
        target_difficulty = 3 if raw_target_difficulty is None else self._bounded(raw_target_difficulty, 1, 5)
        accuracy_by_knowledge = student_profile.get("accuracy_by_knowledge", {})
        recent_question_ids = set(student_profile.get("recent_question_ids", []))
        max_duration = student_profile.get("max_duration_seconds")

        scores: dict[str, float] = {}
        score_details: dict[str, dict[str, float]] = {}
        for index, question_id in enumerate(request.candidate_question_ids):
            feature = request.candidate_features.get(question_id)
            weakness = self._weakness(feature, accuracy_by_knowledge)
            difficulty = feature.difficulty_level if feature and feature.difficulty_level else target_difficulty
            difficulty_fit = max(0.0, 1.0 - abs(difficulty - target_difficulty) / 4.0)
            novelty = feature.novelty if feature and feature.novelty is not None else 0.75
            if question_id in recent_question_ids:
                novelty = min(novelty, 0.1)
            similarity = feature.similarity if feature and feature.similarity is not None else 0.5
            prerequisite = feature.prerequisite_ready if feature and feature.prerequisite_ready is not None else 0.8
            duration_fit = self._duration_fit(feature.estimated_duration_seconds if feature else None, max_duration)

            detail = {
                "weakness": weakness,
                "difficulty_fit": difficulty_fit,
                "novelty": novelty,
                "similarity": similarity,
                "prerequisite_ready": prerequisite,
                "duration_fit": duration_fit,
            }
            score = (
                weakness * 0.35
                + difficulty_fit * 0.20
                + novelty * 0.15
                + similarity * 0.15
                + prerequisite * 0.10
                + duration_fit * 0.05
                - index * 0.0001
            )
            scores[question_id] = round(max(0.0, min(score, 1.0)), 4)
            score_details[question_id] = {key: round(value, 4) for key, value in detail.items()}

        ranked_ids = sorted(request.candidate_question_ids, key=lambda item: (-scores[item], request.candidate_question_ids.index(item)))
        return RecommendationRankResponse(
            success=True,
            message="Candidates were ranked by the low-latency rule demo. The scoring service can be replaced by a trained ranker later.",
            ranked_question_ids=ranked_ids,
            scores=scores,
            score_details=score_details,
            processing_mode="rule_demo",
            fallback_required=False,
        )

    async def precompute(self) -> dict:
        return {
            "success": True,
            "message": "Demo mode uses request candidates directly. Redis/Celery precompute remains optional for production.",
            "processing_mode": "rule_demo",
        }

    def _weakness(self, feature, accuracy_by_knowledge: dict) -> float:
        if feature and feature.knowledge_gap is not None:
            return feature.knowledge_gap
        if feature and feature.knowledge_point_ids:
            values = [1.0 - self._bounded(accuracy_by_knowledge.get(point_id, 0.5), 0, 1) for point_id in feature.knowledge_point_ids]
            return sum(values) / len(values)
        return 0.5

    def _duration_fit(self, duration: int | None, maximum: int | None) -> float:
        if not duration or not maximum:
            return 0.8
        return 1.0 if duration <= maximum else max(0.0, maximum / duration)

    def _bounded(self, value, minimum: float, maximum: float) -> float:
        try:
            return max(minimum, min(float(value), maximum))
        except (TypeError, ValueError):
            return minimum
