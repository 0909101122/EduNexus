import asyncio

from app.schemas.demo import DemoRunRequest
from app.schemas.knowledge import KnowledgeLinkRequest, KnowledgePointInput
from app.schemas.question import QuestionStructureRequest
from app.schemas.recommendation import RecommendationCandidateFeatures, RecommendationRankRequest
from app.services.demo_service import DemoService
from app.services.knowledge_link_service import KnowledgeLinkService
from app.services.question_parse_service import QuestionParseService
from app.services.recommendation_service import RecommendationService


def test_rule_parser_structures_multiple_questions():
    response = asyncio.run(
        QuestionParseService().structure(
            QuestionStructureRequest(
                subject="数学",
                markdown=(
                    "1. 解方程 x²-5x+6=0。\n答案：x=2 或 x=3\n解析：因式分解。\n\n"
                    "2. 下列结论正确的是（ ）\nA. 结论一\nB. 结论二\n答案：B"
                ),
            )
        )
    )

    assert response.success is True
    assert response.processing_mode == "rule_demo"
    assert len(response.questions) == 2
    assert response.questions[1].question_type == "single_choice"
    assert response.questions[1].correct_answer == "B"


def test_keyword_linker_prefers_matching_knowledge_point():
    candidates = [
        KnowledgePointInput(
            knowledge_point_id="kp-1",
            name="一元二次方程",
            keywords=["解方程", "因式分解"],
            subject="数学",
        ),
        KnowledgePointInput(
            knowledge_point_id="kp-2",
            name="一次函数",
            keywords=["函数图像"],
            subject="数学",
        ),
    ]
    response = asyncio.run(
        KnowledgeLinkService().link(
            KnowledgeLinkRequest(
                question_content="请使用因式分解法解方程 x²-5x+6=0",
                subject="数学",
                knowledge_candidates=candidates,
            )
        )
    )

    assert response.success is True
    assert response.candidates[0].knowledge_point_id == "kp-1"
    assert response.candidates[0].is_primary is True


def test_recommendation_rule_uses_student_weakness():
    response = asyncio.run(
        RecommendationService().rank(
            RecommendationRankRequest(
                student_id="student-1",
                candidate_question_ids=["q-strong", "q-weak"],
                candidate_features={
                    "q-strong": RecommendationCandidateFeatures(knowledge_point_ids=["kp-strong"]),
                    "q-weak": RecommendationCandidateFeatures(knowledge_point_ids=["kp-weak"]),
                },
                context={
                    "student_profile": {
                        "accuracy_by_knowledge": {"kp-strong": 0.9, "kp-weak": 0.2},
                        "target_difficulty": 3,
                    }
                },
            )
        )
    )

    assert response.success is True
    assert response.fallback_required is False
    assert response.ranked_question_ids[0] == "q-weak"


def test_demo_flow_returns_confirmable_persistence_payload():
    request = DemoRunRequest(
        tenant_id="demo-tenant",
        student_id="student-1",
        subject="数学",
        grade="九年级",
        markdown="1. 使用因式分解法解方程 x²-5x+6=0。\n答案：x=2 或 x=3",
        knowledge_candidates=[
            KnowledgePointInput(
                knowledge_point_id="kp-1",
                name="一元二次方程",
                keywords=["解方程", "因式分解"],
                subject="数学",
                grade="九年级",
            )
        ],
        student_profile={"completed_questions": 10, "recent_accuracy": 0.6},
    )
    response = asyncio.run(DemoService().run(request))

    assert response.success is True
    assert response.persistence_payload["write_policy"] == "confirm_before_persist"
    assert len(response.persistence_payload["questions"]) == 1
    assert response.teacher_report and response.teacher_report.success is True
    assert response.parent_report and response.parent_report.success is True
