import re
from typing import Any

from app.schemas.question import QuestionStructureRequest, QuestionStructureResponse, StructuredQuestion


class QuestionParseService:
    """可被模型实现替换的题目结构化规则服务。

    目标输入：MinerU markdown/json + 图片 URL + 候选知识点。
    目标输出：项目标准题目 JSON。
    """

    async def structure(self, request: QuestionStructureRequest) -> QuestionStructureResponse:
        has_content = bool(request.markdown or request.mineru_json)
        if not has_content:
            return QuestionStructureResponse(
                success=False,
                message="No markdown or MinerU json provided for question structuring.",
                questions=[],
                fallback_required=True,
            )

        raw_questions = self._extract_raw_questions(request)
        questions = [
            self._normalize_question(raw, index, request.knowledge_candidates)
            for index, raw in enumerate(raw_questions, start=1)
        ]
        questions = [question for question in questions if question.question_content.strip()]

        if not questions:
            return QuestionStructureResponse(
                success=False,
                message="Rule parser did not find a valid question. Manual input is required.",
                questions=[],
                fallback_required=True,
                warnings=["无法从输入内容中识别有效题干"],
            )

        return QuestionStructureResponse(
            success=True,
            message="Questions were normalized by the built-in rule demo. Teacher confirmation is recommended.",
            questions=questions,
            processing_mode="rule_demo",
            fallback_required=False,
            warnings=["当前未启用题目结构化模型，复杂公式、跨页题目和图片题需要人工核对"],
        )

    def _extract_raw_questions(self, request: QuestionStructureRequest) -> list[dict[str, Any] | str]:
        if request.mineru_json:
            extracted = self._extract_from_mineru(request.mineru_json)
            if extracted:
                return extracted
        return self._split_markdown(request.markdown or "")

    def _extract_from_mineru(self, payload: dict[str, Any]) -> list[dict[str, Any] | str]:
        for key in ("questions", "items", "question_list"):
            value = payload.get(key)
            if isinstance(value, list):
                return value

        data = payload.get("data")
        if isinstance(data, dict):
            nested = self._extract_from_mineru(data)
            if nested:
                return nested

        for key in ("markdown", "md", "text", "content"):
            value = payload.get(key)
            if isinstance(value, str) and value.strip():
                return self._split_markdown(value)

        content_list = payload.get("content_list")
        if isinstance(content_list, list):
            text = "\n".join(
                str(item.get("text", ""))
                for item in content_list
                if isinstance(item, dict) and item.get("text")
            )
            return self._split_markdown(text)
        return []

    def _split_markdown(self, markdown: str) -> list[str]:
        text = markdown.replace("\r\n", "\n").strip()
        if not text:
            return []

        marker = re.compile(r"(?m)^(?=\s*(?:#{1,6}\s*)?(?:第\s*[一二三四五六七八九十百\d]+\s*题|[（(]?\d+[）).、．]\s+))")
        starts = [match.start() for match in marker.finditer(text)]
        if len(starts) <= 1:
            return [text]
        starts.append(len(text))
        return [text[starts[index]:starts[index + 1]].strip() for index in range(len(starts) - 1)]

    def _normalize_question(
        self,
        raw: dict[str, Any] | str,
        index: int,
        knowledge_candidates: list[dict[str, Any]],
    ) -> StructuredQuestion:
        if isinstance(raw, dict):
            content = self._first_text(raw, "question_content", "stem", "question", "content", "text")
            options = self._normalize_options(raw.get("options"))
            answer = self._normalize_answer(raw.get("correct_answer", raw.get("answer")))
            analysis = self._first_text(raw, "answer_analysis", "analysis", "explanation") or None
            question_type = self._first_text(raw, "question_type", "type") or None
            difficulty = self._normalize_difficulty(raw.get("difficulty_level", raw.get("difficulty")))
            raw_payload = raw
        else:
            content, options, answer, analysis = self._parse_text_block(raw)
            question_type = None
            difficulty = None
            raw_payload = {"text": raw}

        question_type = question_type or self._infer_question_type(content, options, answer)
        difficulty = difficulty or self._estimate_difficulty(content)
        confidence = 0.45
        if content:
            confidence += 0.2
        if options:
            confidence += 0.1
        if answer:
            confidence += 0.15
        if analysis:
            confidence += 0.05

        return StructuredQuestion(
            source_index=index,
            question_content=content.strip(),
            question_type=question_type,
            options=options,
            correct_answer=answer,
            answer_analysis=analysis,
            knowledge_points=knowledge_candidates,
            difficulty_level=difficulty,
            estimated_duration_seconds=self._estimate_duration(question_type, difficulty),
            confidence=min(round(confidence, 4), 0.95),
            needs_review=True,
            raw=raw_payload,
        )

    def _parse_text_block(self, block: str) -> tuple[str, list[str], str | list[str] | None, str | None]:
        lines = [line.strip() for line in block.splitlines() if line.strip()]
        content_lines: list[str] = []
        options: list[str] = []
        answer: str | list[str] | None = None
        analysis_lines: list[str] = []
        in_analysis = False

        for line in lines:
            option_match = re.match(r"^([A-H])[.、．:：)）]\s*(.+)$", line, re.IGNORECASE)
            answer_match = re.match(r"^(?:正确答案|参考答案|答案)\s*[:：]\s*(.+)$", line)
            analysis_match = re.match(r"^(?:答案解析|解析)\s*[:：]\s*(.*)$", line)
            if option_match:
                options.append(f"{option_match.group(1).upper()}. {option_match.group(2).strip()}")
            elif answer_match:
                answer = self._normalize_answer(answer_match.group(1))
                in_analysis = False
            elif analysis_match:
                in_analysis = True
                if analysis_match.group(1):
                    analysis_lines.append(analysis_match.group(1).strip())
            elif in_analysis:
                analysis_lines.append(line)
            else:
                content_lines.append(line)

        content = "\n".join(content_lines)
        content = re.sub(r"^(?:#{1,6}\s*)?(?:第\s*[一二三四五六七八九十百\d]+\s*题|[（(]?\d+[）).、．])\s*", "", content)
        return content, options, answer, "\n".join(analysis_lines) or None

    def _normalize_options(self, value: Any) -> list[str]:
        if isinstance(value, dict):
            return [f"{key}. {text}" for key, text in value.items()]
        if isinstance(value, list):
            return [str(item).strip() for item in value if str(item).strip()]
        return []

    def _normalize_answer(self, value: Any) -> str | list[str] | None:
        if value is None:
            return None
        if isinstance(value, list):
            return [str(item).strip() for item in value]
        text = str(value).strip()
        if re.fullmatch(r"[A-H](?:\s*[,，、/]\s*[A-H])+", text, re.IGNORECASE):
            return re.findall(r"[A-H]", text.upper())
        return text or None

    def _normalize_difficulty(self, value: Any) -> int | None:
        if value is None:
            return None
        mapping = {"easy": 1, "简单": 1, "medium": 3, "中等": 3, "hard": 5, "困难": 5}
        if str(value).lower() in mapping:
            return mapping[str(value).lower()]
        try:
            return max(1, min(5, int(value)))
        except (TypeError, ValueError):
            return None

    def _infer_question_type(self, content: str, options: list[str], answer: Any) -> str:
        if options:
            answer_count = len(answer) if isinstance(answer, list) else len(re.findall(r"[A-H]", str(answer or "")))
            return "multiple_choice" if answer_count > 1 else "single_choice"
        if any(keyword in content for keyword in ("正确还是错误", "判断正误", "对或错")):
            return "true_false"
        if re.search(r"_{3,}|（\s*）|\(\s*\)", content):
            return "fill_blank"
        return "short_answer"

    def _estimate_difficulty(self, content: str) -> int:
        score = 2
        if len(content) > 120:
            score += 1
        if len(content) > 260 or any(token in content for token in ("综合", "证明", "推导", "最优", "函数")):
            score += 1
        return min(score, 5)

    def _estimate_duration(self, question_type: str, difficulty: int) -> int:
        base = {
            "single_choice": 60,
            "multiple_choice": 90,
            "true_false": 45,
            "fill_blank": 90,
            "short_answer": 180,
        }.get(question_type, 120)
        return base + max(0, difficulty - 2) * 30

    def _first_text(self, payload: dict[str, Any], *keys: str) -> str:
        for key in keys:
            value = payload.get(key)
            if value is not None and str(value).strip():
                return str(value).strip()
        return ""
