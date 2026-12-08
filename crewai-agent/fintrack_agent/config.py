"""Reads the agent settings from environment variables (or a local .env)."""

import os
from dataclasses import dataclass, field

DEFAULT_MODEL = "gemini/gemini-2.5-flash"
DEFAULT_API_URL = "http://localhost:3000/api"


class ConfigError(Exception):
    """A required setting is missing or invalid."""


@dataclass(frozen=True)
class Config:
    gemini_api_key: str = field(repr=False)
    model: str = DEFAULT_MODEL
    api_url: str = DEFAULT_API_URL


def load_config(env: dict[str, str] | None = None) -> Config:
    """Builds the config from `env` (defaults to os.environ). The key is never printed."""
    env = os.environ if env is None else env
    key = (env.get("GEMINI_API_KEY") or "").strip()
    if not key:
        raise ConfigError("Falta GEMINI_API_KEY: ponla en crewai-agent/.env o en una variable de entorno.")
    api_url = (env.get("FINTRACK_API_URL") or DEFAULT_API_URL).strip().rstrip("/")
    if not api_url.startswith(("http://", "https://")):
        raise ConfigError("FINTRACK_API_URL debe empezar por http:// o https://")
    model = (env.get("MODEL") or DEFAULT_MODEL).strip()
    return Config(gemini_api_key=key, model=model, api_url=api_url)
