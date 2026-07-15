from typing import TypedDict


class ParentReportState(TypedDict, total=False):
    tenant_id: str
    parent_id: str
    student_id: str
    period: str
    evidence: list[dict]
    report: str
