from fastapi import APIRouter, UploadFile

from app.schemas.document import DocumentParseResponse
from app.services.mineru_service import MineruService

router = APIRouter()
mineru_service = MineruService()


@router.post("/parse", response_model=DocumentParseResponse)
async def parse_document(file: UploadFile | None = None):
    return await mineru_service.parse(file)
