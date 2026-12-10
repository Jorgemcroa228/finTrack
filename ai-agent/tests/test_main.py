import pytest
from fastapi.testclient import TestClient

from app.api_client import FinTrackUnavailable, SessionExpired
from app.config import Config
from app.main import EXPIRED, NO_SESSION, UNAVAILABLE, create_app
from app.schemas import MAX_QUESTION_LENGTH, RespuestaFinanciera

CONFIG = Config(gemini_api_key="k", cors_origin="http://localhost:4200")
TOKEN = "header.payload.signature"
AUTH = {"Authorization": f"Bearer {TOKEN}"}


class FakeRunner:
    def __init__(self, error: Exception | None = None):
        self.error = error
        self.calls = []

    def __call__(self, token, pregunta):
        self.calls.append((token, pregunta))
        if self.error:
            raise self.error
        return RespuestaFinanciera(respuesta="Tu balance es $ 60,00.", cifras=[{"concepto": "Balance", "valor": "60"}],
                                   herramientas_usadas=["resumen_financiero"])


def client_with(runner):
    return TestClient(create_app(CONFIG, runner))


def test_health():
    assert client_with(FakeRunner()).get("/health").json() == {"status": "ok"}


def test_chat_returns_the_structured_answer_and_passes_the_token():
    runner = FakeRunner()
    response = client_with(runner).post("/chat", json={"pregunta": "  ¿Mi balance?  "}, headers=AUTH)

    assert response.status_code == 200
    body = response.json()
    assert body["respuesta"] == "Tu balance es $ 60,00."
    assert body["cifras"] == [{"concepto": "Balance", "valor": "60"}]
    assert body["fuera_de_tema"] is False
    assert runner.calls == [(TOKEN, "¿Mi balance?")]


@pytest.mark.parametrize("headers", [{}, {"Authorization": "Bearer "}, {"Authorization": "Basic abc"}])
def test_without_token_is_401_and_the_agent_is_not_called(headers):
    runner = FakeRunner()
    response = client_with(runner).post("/chat", json={"pregunta": "¿Mi balance?"}, headers=headers)

    assert response.status_code == 401
    assert response.json() == {"detail": NO_SESSION}
    assert runner.calls == []


@pytest.mark.parametrize("body", [{"pregunta": ""}, {"pregunta": "   "},
                                  {"pregunta": "x" * (MAX_QUESTION_LENGTH + 1)}, {}])
def test_invalid_question_is_400(body):
    runner = FakeRunner()
    response = client_with(runner).post("/chat", json=body, headers=AUTH)

    assert response.status_code == 400
    assert response.json()["detail"]
    assert runner.calls == []


@pytest.mark.parametrize("error, status, detail", [
    (SessionExpired("x"), 401, EXPIRED),
    (FinTrackUnavailable("backend caído"), 502, UNAVAILABLE),
    (RuntimeError("Gemini 429 quota"), 502, UNAVAILABLE),
])
def test_errors_have_clear_messages_without_technical_details(error, status, detail):
    response = client_with(FakeRunner(error)).post("/chat", json={"pregunta": "¿Mi balance?"}, headers=AUTH)

    assert response.status_code == status
    assert response.json() == {"detail": detail}


def test_cors_only_for_the_configured_origin():
    client = client_with(FakeRunner())
    preflight = {"Access-Control-Request-Method": "POST", "Access-Control-Request-Headers": "authorization,content-type"}

    allowed = client.options("/chat", headers={"Origin": "http://localhost:4200", **preflight})
    denied = client.options("/chat", headers={"Origin": "https://evil.example.com", **preflight})

    assert allowed.headers.get("access-control-allow-origin") == "http://localhost:4200"
    assert "access-control-allow-origin" not in denied.headers


def test_missing_key_fails_at_startup(monkeypatch):
    from app.config import ConfigError

    monkeypatch.delenv("GEMINI_API_KEY", raising=False)
    monkeypatch.setattr("app.main.load_dotenv", lambda: None)
    with pytest.raises(ConfigError):
        create_app()
