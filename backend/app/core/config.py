from functools import lru_cache

from pydantic import Field
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    app_name: str = "TraceGuard"
    app_env: str = "production"
    database_url: str = "sqlite:///./traceguard.db"
    cognito_region: str | None = None
    cognito_user_pool_id: str | None = None
    cognito_app_client_id: str | None = None
    location_retention_days: int = Field(default=90, ge=1)

    model_config = SettingsConfigDict(env_file=".env", extra="ignore")

    def validate_runtime_configuration(self) -> None:
        if self.app_env.lower() == "development":
            return

        missing = [
            name
            for name, value in (
                ("COGNITO_REGION", self.cognito_region),
                ("COGNITO_USER_POOL_ID", self.cognito_user_pool_id),
                ("COGNITO_APP_CLIENT_ID", self.cognito_app_client_id),
            )
            if not value
        ]
        if missing:
            raise RuntimeError(f"Missing required production settings: {', '.join(missing)}")
        if not self.database_url.startswith("postgresql+psycopg://"):
            raise RuntimeError("Production requires a PostgreSQL DATABASE_URL using psycopg.")


@lru_cache
def get_settings() -> Settings:
    return Settings()
