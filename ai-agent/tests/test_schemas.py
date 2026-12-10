from decimal import Decimal

import pytest
from pydantic import ValidationError

from app.schemas import MAX_QUESTION_LENGTH, ChatRequest, RespuestaFinanciera


def test_question_is_trimmed():
    assert ChatRequest(pregunta="  ¿Mi balance?  ").pregunta == "¿Mi balance?"


@pytest.mark.parametrize("pregunta", ["", "   ", "x" * (MAX_QUESTION_LENGTH + 1)])
def test_blank_or_too_long_question_is_rejected(pregunta):
    with pytest.raises(ValidationError):
        ChatRequest(pregunta=pregunta)


def test_question_at_the_limit_is_accepted():
    assert len(ChatRequest(pregunta="x" * MAX_QUESTION_LENGTH).pregunta) == MAX_QUESTION_LENGTH


def test_answer_defaults_and_exact_amounts():
    answer = RespuestaFinanciera(respuesta="Hola", cifras=[{"concepto": "Balance", "valor": "1500.50"}])

    assert answer.cifras[0].valor == Decimal("1500.50")
    assert answer.herramientas_usadas == []
    assert answer.fuera_de_tema is False
