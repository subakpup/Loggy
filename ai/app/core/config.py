from pydantic_settings import BaseSettings, SettingsConfigDict

class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", env_file_encoding="utf-8")

    LLM_PROVIDER: str = "gms"

    GMS_API_KEY: str
    GMS_BASE_URL: str
    GMS_MODEL: str = "gpt-5"


settings = Settings()