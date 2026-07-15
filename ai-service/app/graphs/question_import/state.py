from typing import TypedDict


class QuestionImportState(TypedDict, total=False):
    tenant_id: str
    import_record_id: str
    markdown: str
    structured_questions: list[dict]
    messages: list[dict]
