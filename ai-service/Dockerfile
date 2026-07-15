FROM python:3.11-slim

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    PIP_NO_CACHE_DIR=1

WORKDIR /app

ARG REQUIREMENTS_FILE=requirements.txt

COPY requirements*.txt ./
RUN pip install --upgrade pip && pip install -r ${REQUIREMENTS_FILE}

COPY app ./app

RUN useradd --create-home --uid 10001 edunexus \
    && chown -R edunexus:edunexus /app

USER edunexus

EXPOSE 8000

CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
