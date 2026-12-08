import pytest

from fintrack_agent.config import ConfigError, DEFAULT_API_URL, DEFAULT_MODEL, load_config


def test_defaults_and_key_hidden_from_repr():
    config = load_config({"GEMINI_API_KEY": "secret-key"})

    assert config.model == DEFAULT_MODEL
    assert config.api_url == DEFAULT_API_URL
    assert "secret-key" not in repr(config)


def test_missing_key_is_a_clear_error():
    with pytest.raises(ConfigError, match="GEMINI_API_KEY"):
        load_config({})


def test_trims_trailing_slash_and_rejects_bad_url():
    assert load_config({"GEMINI_API_KEY": "k", "FINTRACK_API_URL": "https://api.example.com/api/"}).api_url == (
        "https://api.example.com/api"
    )
    with pytest.raises(ConfigError, match="FINTRACK_API_URL"):
        load_config({"GEMINI_API_KEY": "k", "FINTRACK_API_URL": "ftp://x"})
