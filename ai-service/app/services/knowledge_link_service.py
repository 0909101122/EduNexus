import re

from app.schemas.knowledge import KnowledgeCandidate, KnowledgeLinkRequest, KnowledgeLinkResponse, KnowledgePointInput


class KnowledgeLinkService:
    """可被向量召回和分类模型替换的知识点规则服务。

    推荐路线：Milvus 召回候选知识点 -> reranker 精排 -> 多标签分类/规则约束 -> 返回主知识点和相关知识点。
    """

    async def link(self, request: KnowledgeLinkRequest) -> KnowledgeLinkResponse:
        if not request.question_content.strip():
            return KnowledgeLinkResponse(
                success=False,
                message="question_content is empty.",
                candidates=[],
            )

        if not request.knowledge_candidates:
            return KnowledgeLinkResponse(
                success=True,
                message="No knowledge candidates supplied. Return empty result for manual confirmation.",
                candidates=[],
                requires_manual_review=True,
            )

        ranked = []
        for candidate in request.knowledge_candidates:
            score, reason = self._score_candidate(request, candidate)
            if score > 0:
                ranked.append((candidate, score, reason))
        ranked.sort(key=lambda item: (-item[1], item[0].knowledge_point_id))
        ranked = ranked[: request.candidate_limit]

        candidates = [
            KnowledgeCandidate(
                knowledge_point_id=item.knowledge_point_id,
                name=item.name,
                score=round(score, 4),
                is_primary=index == 0 and score >= 0.3,
                reason=reason,
            )
            for index, (item, score, reason) in enumerate(ranked)
        ]
        top_score = candidates[0].score if candidates else 0.0
        return KnowledgeLinkResponse(
            success=True,
            message="Knowledge candidates were ranked by keyword rules. Teacher confirmation is recommended.",
            candidates=candidates,
            processing_mode="keyword_rule_demo",
            requires_manual_review=top_score < 0.65,
        )

    def _score_candidate(self, request: KnowledgeLinkRequest, candidate: KnowledgePointInput) -> tuple[float, str]:
        content = self._normalize(request.question_content)
        terms = [candidate.name, *candidate.aliases, *candidate.keywords]
        matched = [term for term in terms if term and self._normalize(term) in content]

        content_tokens = self._tokens(content)
        term_tokens = self._tokens(" ".join(terms))
        overlap = len(content_tokens & term_tokens) / max(1, len(term_tokens))
        score = min(0.85, len(matched) * 0.22 + overlap * 0.55)

        if candidate.subject and request.subject and candidate.subject != request.subject:
            score *= 0.2
        if candidate.grade and request.grade and candidate.grade != request.grade:
            score *= 0.65

        reason = "、".join(matched[:3]) if matched else "题干与知识点关键词存在部分重合"
        return min(score, 1.0), reason

    def _normalize(self, text: str) -> str:
        return re.sub(r"\s+", "", text).lower()

    def _tokens(self, text: str) -> set[str]:
        normalized = text.lower()
        latin = set(re.findall(r"[a-z0-9_]{2,}", normalized))
        chinese_chunks = re.findall(r"[\u4e00-\u9fff]+", normalized)
        chinese = {
            chunk[index:index + 2]
            for chunk in chinese_chunks
            for index in range(max(0, len(chunk) - 1))
        }
        return latin | chinese
