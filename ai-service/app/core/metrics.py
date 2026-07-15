from prometheus_client import CONTENT_TYPE_LATEST, Counter, Histogram, generate_latest
from starlette.responses import Response

REQUEST_COUNT = Counter(
    "edunexus_ai_http_requests_total",
    "Total HTTP requests handled by EduNexus AI Service.",
    ("method", "path", "status"),
)
REQUEST_LATENCY = Histogram(
    "edunexus_ai_http_request_duration_seconds",
    "HTTP request latency for EduNexus AI Service.",
    ("method", "path"),
)


def record_request(method: str, path: str, status: int, elapsed_seconds: float) -> None:
    REQUEST_COUNT.labels(method=method, path=path, status=str(status)).inc()
    REQUEST_LATENCY.labels(method=method, path=path).observe(elapsed_seconds)


def metrics_response() -> Response:
    return Response(content=generate_latest(), media_type=CONTENT_TYPE_LATEST)
