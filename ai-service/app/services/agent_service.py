from app.schemas.agent import AgentRunRequest, AgentRunResponse
from app.schemas.knowledge import KnowledgeLinkRequest, KnowledgePointInput
from app.schemas.question import QuestionStructureRequest
from app.services.knowledge_link_service import KnowledgeLinkService
from app.services.question_parse_service import QuestionParseService
from app.services.report_service import ReportService


class AgentService:
    """Agent 统一入口和无模型降级实现。

    当前固定教师端、家长端、题目导入三类 Agent 的输入输出和降级语义。
    """

    def __init__(self) -> None:
        self.report_service = ReportService()
        self.question_service = QuestionParseService()
        self.knowledge_service = KnowledgeLinkService()

    async def run(self, agent_type: str, request: AgentRunRequest) -> AgentRunResponse:
        if not request.input.strip():
            return AgentRunResponse(
                success=False,
                message="Agent input is empty.",
                output=None,
                data={"agent_type": agent_type},
            )

        if agent_type in {"teacher", "parent_report"}:
            report_type = "teacher" if agent_type == "teacher" else "parent"
            return await self.report_service.generate(report_type, request.context)

        if agent_type == "question_import":
            structure = await self.question_service.structure(
                QuestionStructureRequest(
                    tenant_id=request.tenant_id,
                    grade=request.context.get("grade"),
                    subject=request.context.get("subject"),
                    exam_type=request.context.get("exam_type"),
                    markdown=request.input,
                )
            )
            links = []
            raw_candidates = request.context.get("knowledge_candidates", [])
            candidates = [KnowledgePointInput.model_validate(item) for item in raw_candidates]
            for question in structure.questions:
                result = await self.knowledge_service.link(
                    KnowledgeLinkRequest(
                        tenant_id=request.tenant_id,
                        question_content=question.question_content,
                        subject=request.context.get("subject"),
                        grade=request.context.get("grade"),
                        knowledge_candidates=candidates,
                    )
                )
                links.append(result.model_dump())
            return AgentRunResponse(
                success=structure.success,
                message="Question import demo completed with rule-based nodes.",
                output=f"识别到 {len(structure.questions)} 道题，请教师确认后入库。",
                data={"questions": structure.model_dump(), "knowledge_links": links, "processing_mode": "rule_demo"},
            )

        return AgentRunResponse(success=False, message=f"Unsupported agent type: {agent_type}.")
