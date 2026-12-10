FROM python:3.12.8-slim-bookworm

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    PIP_NO_CACHE_DIR=1

RUN groupadd -r nightwatch && useradd -r -g nightwatch nightwatch

WORKDIR /app

COPY ai-service/pyproject.toml ./
COPY ai-service/README.md ./
COPY ai-service/app ./app
COPY playbooks /app/playbooks

RUN pip install --upgrade pip && pip install ".[dev]"

RUN chown -R nightwatch:nightwatch /app
USER nightwatch

EXPOSE 8001
HEALTHCHECK --interval=15s --timeout=5s --retries=5 --start-period=15s \
  CMD python -c "import urllib.request; urllib.request.urlopen('http://127.0.0.1:8001/health', timeout=3)" || exit 1

CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8001"]
