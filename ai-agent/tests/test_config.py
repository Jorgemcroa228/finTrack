import pytest

from app.config import DEFAULT_API_URL, DEFAULT_CORS_ORIGIN, DEFAULT_MODEL, ConfigError, load_config


def test_defaults_and_key_hidden_from_repr():
    config = load_config({"GEMINI_API_KEY": "secret-key"})

    assert config.model == DEFAULT_MODEL
    assert config.api_url == DEFAULT_API_URL
    assert config.cors_origin == DEFAULT_CORS_ORIGIN
    assert "secret-key" not in repr(config)


def test_missing_key_is_a_clear_error():
    with pytest.raises(ConfigError, match="GEMINI_API_KEY"):
        load_config({})
    with pytest.raises(ConfigError, match="GEMINI_API_KEY"):
        load_config({"GEMINI_API_KEY": "   "})


def test_trims_trailing_slash_and_rejects_bad_urls():
    config = load_config({"GEMINI_API_KEY": "k", "FINTRACK_API_URL": "https://api.example.com/api/",
                          "CORS_ALLOWED_ORIGIN": "https://fintrack.example.com/"})
    assert config.api_url == "https://api.example.com/api"
    assert config.cors_origin == "https://fintrack.example.com"
    with pytest.raises(ConfigError, match="FINTRACK_API_URL"):
        load_config({"GEMINI_API_KEY": "k", "FINTRACK_API_URL": "ftp://x"})
    with pytest.raises(ConfigError, match="CORS_ALLOWED_ORIGIN"):
        load_config({"GEMINI_API_KEY": "k", "CORS_ALLOWED_ORIGIN": "localhost:4200"})


def test_model_can_be_changed():
    assert load_config({"GEMINI_API_KEY": "k", "MODEL": "gemini-2.5-pro"}).model == "gemini-2.5-pro"
