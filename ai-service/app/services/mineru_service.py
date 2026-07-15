from fastapi import UploadFile

from app.core.config import settings
from app.schemas.document import DocumentParseResponse


class MineruService:
    """MinerU 适配服务骨架。

    后续支持两种模式：
    - external：调用外部 MinerU API。
    - local：私有化部署 MinerU 服务或本地推理服务。
    """

    async def parse(self, file: UploadFile | None = None) -> DocumentParseResponse:
        if file is None:
            return DocumentParseResponse(
                success=False,
                message="No file uploaded.",
                task_id=None,
            )

        if not settings.mineru_base_url:
            return DocumentParseResponse(
                success=False,
                message=(
                    "MinerU is not configured. Set MINERU_BASE_URL/MINERU_API_KEY "
                    "or keep document parsing in Java legacy flow."
                ),
                task_id=None,
                raw_result={
                    "mode": settings.mineru_mode,
                    "filename": file.filename,
                },
            )

        return DocumentParseResponse(
            success=False,
            message="MinerU adapter is configured but HTTP integration is not wired yet.",
            task_id=None,
            raw_result={
                "mode": settings.mineru_mode,
                "base_url_configured": True,
                "filename": file.filename,
            },
        )
