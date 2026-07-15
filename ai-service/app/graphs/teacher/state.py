from typing import TypedDict


class TeacherAgentState(TypedDict, total=False):
    tenant_id: str
    teacher_id: str
    class_id: str
    task: str
    context: dict
    output: str
