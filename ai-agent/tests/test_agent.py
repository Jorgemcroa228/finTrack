from datetime import date
from decimal import Decimal

import pytest

from app.agent import OFF_TOPIC_ANSWER, ask, build_agent, build_model, system_prompt
from app.api_client import SessionExpired
from app.config import Config

from .fakes import FakeClient, call, fake_model, tx

ANSWER = "RespuestaFinanciera"


def test_prompt_has_today_and_the_rules():
    prompt = system_prompt(date(2026, 12, 9))

    assert "2026-12-09" in prompt
    assert OFF_TOPIC_ANSWER in prompt
    assert "Nunca inventes" in prompt


def test_build_model_uses_gemini_with_the_configured_model():
    model = build_model(Config(gemini_api_key="k", model="gemini-2.5-flash"))

    assert model.model.endswith("gemini-2.5-flash")
    assert model.temperature == 0


def test_answers_with_real_figures_from_the_tools():
    client = FakeClient(expenses=[tx(1, "200.50", "2026-11-03", "Alimentación")])
    model = fake_model(
        [call("balance_periodo", {"desde": "2026-11-01", "hasta": "2026-11-30"})],
        [call(ANSWER, {
            "respuesta": "En noviembre gastaste $ 200,50 en Alimentación.",
            "cifras": [{"concepto": "Gastos en Alimentación, nov. 2026", "valor": "200.50"}],
            "herramientas_usadas": ["inventada"],
            "fuera_de_tema": False,
        })],
    )

    answer = ask(build_agent(model, client), "¿Cuánto gasté en Alimentación en noviembre?")

    assert answer.cifras[0].valor == Decimal("200.50")
    assert answer.fuera_de_tema is False
    # Taken from the tools really called, not from the model.
    assert answer.herramientas_usadas == ["balance_periodo"]
    assert ("transactions", "EXPENSE", "2026-11-01", "2026-11-30") in client.calls


def test_off_topic_question_does_not_call_the_api():
    client = FakeClient()
    model = fake_model([call(ANSWER, {"respuesta": OFF_TOPIC_ANSWER, "fuera_de_tema": True})])

    answer = ask(build_agent(model, client), "¿Qué tiempo hace hoy?")

    assert answer.fuera_de_tema is True
    assert answer.herramientas_usadas == []
    assert client.calls == []


def test_expired_session_propagates():
    model = fake_model([call("resumen_financiero", {})])

    with pytest.raises(SessionExpired):
        ask(build_agent(model, FakeClient(expired=True)), "¿Mi balance?")
