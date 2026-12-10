from functools import lru_cache
from pathlib import Path

from pydantic import model_validator
from pydantic_settings import BaseSettings, SettingsConfigDict


def _default_playbooks_dir() -> str:
    resolved = Path(__file__).resolve()
    if len(resolved.parents) > 3 and (resolved.parents[3] / "playbooks").exists():
        return str(resolved.parents[3] / "playbooks")
    return "/app/playbooks"


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", extra="ignore")

    nightwatch_env: str = "dev"
    log_level: str = "INFO"

    ai_service_host: str = "127.0.0.1"
    ai_service_port: int = 8001
    nightwatch_internal_api_token: str = "change-me-internal-java-python-shared-secret"  # noqa: S105

    java_internal_base_url: str = "http://java-backend:8080/internal/v1"
    java_client_timeout_seconds: float = 5.0

    monitoring_provider: str = "prometheus"
    prometheus_base_url: str = "http://prometheus:9090"
    prometheus_timeout_seconds: float = 5.0

    playbooks_dir: str = _default_playbooks_dir()

    llm_provider: str = "ollama"
    ollama_base_url: str = "http://host.docker.internal:11434"
    ollama_model: str = "qwen3:4b"
    ollama_temperature: float = 0.1
    ollama_request_timeout_seconds: float = 40.0
    max_validation_retries: int = 2

    @model_validator(mode="after")
    def validate_prod_secrets(self) -> "Settings":
        if self.nightwatch_env.lower() == "prod" and (
            not self.nightwatch_internal_api_token
            or self.nightwatch_internal_api_token.startswith("change-me")
        ):
            raise ValueError(
                "Default placeholder NIGHTWATCH_INTERNAL_API_TOKEN is forbidden in prod"
            )
        return self


@lru_cache
def get_settings() -> Settings:
    return Settings()
