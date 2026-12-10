"""Reads the agent settings from environment variables (or a local .env)."""

import os
from dataclasses import dataclass, field

DEFAULT_MODEL = "gemini-2.5-flash"
DEFAULT_API_URL = "http://localhost:3000/api"
DEFAULT_CORS_ORIGIN = "http://localhost:4200"


class ConfigError(Exception):
    """A required setting is missing or invalid."""


@dataclass(frozen=True)
class Config:
    gemini_api_key: str = field(repr=False)
    model: str = DEFAULT_MODEL
    api_url: str = DEFAULT_API_URL
    cors_origin: str = DEFAULT_CORS_ORIGIN


def _http_url(value: str, name: str) -> str:
    value = value.strip().rstrip("/")
    if not value.startswith(("http://", "https://")):
        raise ConfigError(f"{name} debe empezar por http:// o https://")
    return value


def load_config(env: dict[str, str] | None = None) -> Config:
    """Builds the config from `env` (defaults to os.environ). The key is never printed."""
    env = os.environ if env is None else env
    key = (env.get("GEMINI_API_KEY") or "").strip()
    if not key:
        raise ConfigError("Falta GEMINI_API_KEY: ponla en ai-agent/.env o en una variable de entorno.")
    return Config(
        gemini_api_key=key,
        model=(env.get("MODEL") or DEFAULT_MODEL).strip(),
        api_url=_http_url(env.get("FINTRACK_API_URL") or DEFAULT_API_URL, "FINTRACK_API_URL"),
        cors_origin=_http_url(env.get("CORS_ALLOWED_ORIGIN") or DEFAULT_CORS_ORIGIN, "CORS_ALLOWED_ORIGIN"),
    )
