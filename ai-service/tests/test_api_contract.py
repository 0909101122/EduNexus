from fastapi.testclient import TestClient

from app.core.config import settings
from app.main import app


def test_demo_api_runs_without_models():
    payload = {
        "tenant_id": "demo-school",
        "student_id": "student-001",
        "subject": "数学",
        "grade": "九年级",
        "markdown": "1. 使用因式分解法解方程 x²-5x+6=0。\n答案：x=2 或 x=3",
        "knowledge_candidates": [
            {
                "knowledge_point_id": "kp-quadratic",
                "name": "一元二次方程",
                "keywords": ["解方程", "因式分解"],
                "subject": "数学",
                "grade": "九年级",
            }
        ],
        "student_profile": {"completed_questions": 10, "recent_accuracy": 0.6},
    }

    with TestClient(app) as client:
        response = client.post("/api/v1/demo/run", json=payload)

    assert response.status_code == 200
    body = response.json()
    assert body["success"] is True
    assert body["processing_mode"] == "rule_demo"
    assert body["persistence_payload"]["write_policy"] == "confirm_before_persist"
    assert body["teacher_report"]["success"] is True
    assert body["parent_report"]["success"] is True


def test_validation_error_uses_standard_error_contract():
    payload = {
        "student_id": "student-001",
        "candidate_question_ids": ["q-1"],
        "timeout_ms": 1,
    }
    with TestClient(app) as client:
        response = client.post("/api/v1/recommendations/rank", json=payload)

    assert response.status_code == 422
    body = response.json()
    assert body["success"] is False
    assert body["error"]["code"] == "VALIDATION_ERROR"
    assert body["request_id"]


def test_optional_service_token_protects_business_endpoints():
    original = settings.ai_service_token
    settings.ai_service_token = "test-service-token"
    try:
        with TestClient(app) as client:
            denied = client.post("/api/v1/demo/run", json={"markdown": "1. 测试题"})
            allowed = client.post(
                "/api/v1/demo/run",
                json={"markdown": "1. 测试题"},
                headers={"X-Service-Token": "test-service-token"},
            )
            health = client.get("/api/v1/health")

        assert denied.status_code == 401
        assert allowed.status_code == 200
        assert health.status_code == 200
    finally:
        settings.ai_service_token = original
