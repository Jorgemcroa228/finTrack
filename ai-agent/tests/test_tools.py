import pytest

from app.api_client import FinTrackUnavailable, SessionExpired
from app.tools import MAX_MOVEMENTS, make_tools

from .fakes import FakeClient, tx


def tools_of(client):
    return {t.name: t for t in make_tools(client)}


def test_exposes_exactly_three_read_only_tools():
    assert set(tools_of(FakeClient())) == {"resumen_financiero", "listar_movimientos", "balance_periodo"}


def test_balance_periodo_adds_up_and_groups_by_category():
    client = FakeClient(
        incomes=[tx(1, "3000000.00", "2026-11-01", "Salario", type="INCOME")],
        expenses=[
            tx(2, "120.50", "2026-11-03", "Alimentación"),
            tx(3, "79.50", "2026-11-10", "Alimentación"),
            tx(4, "500", "2026-11-12", "Transporte"),
            tx(5, "999", "2026-10-30", "Alimentación"),  # outside the period
        ],
    )

    text = tools_of(client)["balance_periodo"].invoke({"desde": "2026-11-01", "hasta": "2026-11-30"})

    assert "Ingresos: $ 3.000.000,00 (1 movimiento(s))" in text
    assert "Gastos: $ 700,00 (3 movimiento(s))" in text
    assert "Balance: $ 2.999.300,00" in text
    # Biggest category first.
    assert text.index("- Transporte: $ 500,00") < text.index("- Alimentación: $ 200,00")
    assert ("transactions", "INCOME", "2026-11-01", "2026-11-30") in client.calls


def test_listar_movimientos_limits_to_the_most_recent():
    expenses = [tx(i, "1", f"2026-01-{(i % 28) + 1:02d}", "Otros gastos") for i in range(MAX_MOVEMENTS + 10)]
    text = tools_of(FakeClient(expenses=expenses))["listar_movimientos"].invoke({"tipo": "expense"})

    lines = text.splitlines()
    assert lines[0].startswith(f"Gastos de todo el historial: {MAX_MOVEMENTS + 10} movimiento(s)")
    assert f"Se muestran los {MAX_MOVEMENTS} más recientes" in lines[0]
    assert len(lines) == 1 + MAX_MOVEMENTS
    assert "2026-01-28" in lines[1]


def test_invalid_input_comes_back_as_a_message_without_calling_the_api():
    client = FakeClient()
    tools = tools_of(client)

    assert "Tipo inválido" in tools["listar_movimientos"].invoke({"tipo": "SAVINGS"})
    assert "AAAA-MM-DD" in tools["balance_periodo"].invoke({"desde": "30/11/2026"})
    assert "posterior" in tools["balance_periodo"].invoke({"desde": "2026-12-01", "hasta": "2026-11-01"})
    assert client.calls == []


def test_resumen_financiero_formats_the_dashboard():
    client = FakeClient(dashboard={
        "totalIncome": 1000, "totalExpense": "250.5", "balance": "749.5",
        "expensesByCategory": [{"category": "Salud", "total": "250.5"}],
        "recent": [tx(1, "250.5", "2026-12-01", "Salud", description="Farmacia")],
    })

    text = tools_of(client)["resumen_financiero"].invoke({})

    assert "Balance: $ 749,50" in text
    assert "- Salud: $ 250,50" in text
    assert "Farmacia" in text


def test_backend_down_propagates_for_a_502():
    class Down(FakeClient):
        def dashboard(self):
            raise FinTrackUnavailable("sin conexión")

    with pytest.raises(FinTrackUnavailable):
        tools_of(Down())["resumen_financiero"].invoke({})


def test_expired_session_propagates_for_a_401():
    with pytest.raises(SessionExpired):
        tools_of(FakeClient(expired=True))["balance_periodo"].invoke({})


def test_each_client_gets_its_own_tools():
    ana = FakeClient(dashboard={"balance": 1})
    luis = FakeClient(dashboard={"balance": 2})
    tools_of(ana)["resumen_financiero"].invoke({})

    assert ana.calls == [("dashboard",)]
    assert luis.calls == []
