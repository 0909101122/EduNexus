from langchain_openai import ChatOpenAI

from app.core.config import settings


def build_chat_model():
    """Build a provider-neutral OpenAI-compatible chat model.

    LLM is optional. If it is not enabled or configuration is incomplete, return None.
    Service code should handle None and provide retrieval/rule fallback.
    """

    if not settings.enable_llm:
        return None
    if not settings.llm_api_key or not settings.llm_model:
        return None

    kwargs = {
        "api_key": settings.llm_api_key,
        "model": settings.llm_model,
        "temperature": settings.llm_temperature,
        "timeout": settings.llm_timeout_seconds,
    }
    if settings.llm_base_url:
        kwargs["base_url"] = settings.llm_base_url

    return ChatOpenAI(**kwargs)
