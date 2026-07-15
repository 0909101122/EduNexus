import sys

from loguru import logger

from app.core.config import settings


def configure_logging() -> None:
    logger.remove()
    logger.add(
        sys.stdout,
        level=settings.log_level.upper(),
        colorize=False,
        enqueue=False,
        backtrace=settings.app_debug,
        diagnose=False,
        format=(
            "{time:YYYY-MM-DD HH:mm:ss.SSS} | {level:<8} | "
            "{extra[service]} | {name}:{line} - {message}"
        ),
    )
    logger.configure(extra={"service": settings.app_name})


def get_logger(name: str | None = None):
    return logger.bind(logger_name=name or "app")
