from decimal import Decimal

import pytest
from pydantic import ValidationError

from fintrack_agent.schemas import Cifra, RespuestaFinanciera


def test_valid_answer_keeps_exact_decimals():
    answer = RespuestaFinanciera.model_validate({
        "respuesta": "Gastaste $ 200,00 en Alimentación.",
        "cifras": [{"concepto": "Alimentación, nov. 2026", "valor": "200.00"}],
        "herramientas_usadas": ["balance_periodo"],
    })

    assert answer.cifras[0].valor == Decimal("200.00")
    assert answer.fuera_de_tema is False


def test_defaults_for_off_topic():
    answer = RespuestaFinanciera(respuesta="Solo finanzas.", fuera_de_tema=True)
    assert answer.cifras == [] and answer.herramientas_usadas == []


def test_rejects_malformed_data():
    with pytest.raises(ValidationError):
        RespuestaFinanciera.model_validate({"cifras": []})  # no respuesta
    with pytest.raises(ValidationError):
        Cifra(concepto="x", valor="mucho")
