"""Read-only CrewAI tools over the FinTrack API (spec 010).

Built with a factory so every tool uses the client holding the user's session
(and tests can pass a fake client). Tools answer in compact Spanish text; bad
input or API problems come back as messages the agent can act on. An expired
session is also recorded in `ToolState`, because CrewAI turns tool exceptions
into text for the model: the CLI checks the flag and asks the user to log in.
"""

from collections import defaultdict
from dataclasses import dataclass
from datetime import date
from decimal import Decimal

from crewai.tools import BaseTool, tool

from .api_client import FinTrackUnavailable, SessionExpired
from .money import format_cop, to_decimal, total

MAX_MOVEMENTS = 50
TYPES = {"INCOME": "Ingresos", "EXPENSE": "Gastos"}


def _parse_date(value: str, label: str) -> str | None:
    value = (value or "").strip()
    if not value:
        return None
    try:
        return date.fromisoformat(value).isoformat()
    except ValueError:
        raise ValueError(f"Fecha {label} inválida ('{value}'): usa AAAA-MM-DD.") from None


def _period(desde: str, hasta: str) -> tuple[str | None, str | None]:
    start, end = _parse_date(desde, "desde"), _parse_date(hasta, "hasta")
    if start and end and start > end:
        raise ValueError("La fecha 'desde' es posterior a 'hasta'.")
    return start, end


def _period_label(start: str | None, end: str | None) -> str:
    if not start and not end:
        return "todo el historial"
    return f"{start or 'el inicio'} a {end or 'hoy'}"


def _category(tx: dict) -> str:
    return (tx.get("category") or {}).get("name", "Sin categoría")


def _by_category(expenses: list[dict]) -> list[tuple[str, Decimal]]:
    sums: dict[str, Decimal] = defaultdict(lambda: Decimal("0"))
    for tx in expenses:
        sums[_category(tx)] += to_decimal(tx["amount"])
    return sorted(sums.items(), key=lambda item: item[1], reverse=True)


def _movement_line(tx: dict) -> str:
    return f"- {tx.get('date')} | {tx.get('description')} | {_category(tx)} | {format_cop(tx['amount'])}"


def resumen_financiero_text(client) -> str:
    data = client.dashboard()
    lines = [
        "Resumen de todo el historial:",
        f"Ingresos totales: {format_cop(data.get('totalIncome', 0))}",
        f"Gastos totales: {format_cop(data.get('totalExpense', 0))}",
        f"Balance: {format_cop(data.get('balance', 0))}",
        "Gastos por categoría:",
    ]
    categories = data.get("expensesByCategory") or []
    lines += [f"- {c['category']}: {format_cop(c['total'])}" for c in categories] or ["- (sin gastos)"]
    lines.append("Últimos movimientos:")
    lines += [_movement_line(tx) for tx in data.get("recent") or []] or ["- (sin movimientos)"]
    return "\n".join(lines)


def listar_movimientos_text(client, tipo: str, desde: str = "", hasta: str = "") -> str:
    tx_type = (tipo or "").strip().upper()
    if tx_type not in TYPES:
        return "Tipo inválido: usa INCOME (ingresos) o EXPENSE (gastos)."
    try:
        start, end = _period(desde, hasta)
    except ValueError as ex:
        return str(ex)
    items = sorted(client.transactions(tx_type, start, end), key=lambda tx: tx.get("date") or "", reverse=True)
    shown = items[:MAX_MOVEMENTS]
    header = f"{TYPES[tx_type]} de {_period_label(start, end)}: {len(items)} movimiento(s), total {format_cop(total(t['amount'] for t in items))}."
    if len(items) > MAX_MOVEMENTS:
        header += f" Se muestran los {MAX_MOVEMENTS} más recientes."
    return "\n".join([header] + [_movement_line(tx) for tx in shown])


def balance_periodo_text(client, desde: str = "", hasta: str = "") -> str:
    try:
        start, end = _period(desde, hasta)
    except ValueError as ex:
        return str(ex)
    incomes = client.transactions("INCOME", start, end)
    expenses = client.transactions("EXPENSE", start, end)
    income_total = total(t["amount"] for t in incomes)
    expense_total = total(t["amount"] for t in expenses)
    lines = [
        f"Balance de {_period_label(start, end)}:",
        f"Ingresos: {format_cop(income_total)} ({len(incomes)} movimiento(s))",
        f"Gastos: {format_cop(expense_total)} ({len(expenses)} movimiento(s))",
        f"Balance: {format_cop(income_total - expense_total)}",
        "Gastos por categoría:",
    ]
    lines += [f"- {name}: {format_cop(value)}" for name, value in _by_category(expenses)] or ["- (sin gastos)"]
    return "\n".join(lines)


SESSION_EXPIRED_MESSAGE = "La sesión del usuario venció. No sigas consultando datos."


@dataclass
class ToolState:
    """What happened during the run, read by the CLI afterwards."""

    session_expired: bool = False


def make_tools(client, state: ToolState | None = None) -> list[BaseTool]:
    """The three read-only tools, bound to the user's API client."""
    state = state if state is not None else ToolState()

    def _safe(fn):
        def wrapper(*args, **kwargs):
            try:
                return fn(*args, **kwargs)
            except SessionExpired:
                state.session_expired = True
                return SESSION_EXPIRED_MESSAGE
            except FinTrackUnavailable as ex:
                return f"No se pudieron consultar los datos: {ex}"
        return wrapper

    @tool("resumen_financiero")
    def resumen_financiero() -> str:
        """Resumen de TODO el historial del usuario: ingresos totales, gastos totales,
        balance, gastos por categoría y últimos movimientos. Sin parámetros."""
        return _safe(resumen_financiero_text)(client)

    @tool("listar_movimientos")
    def listar_movimientos(tipo: str, desde: str = "", hasta: str = "") -> str:
        """Lista los movimientos de un tipo en un período (máximo 50, los más recientes).
        tipo: 'INCOME' (ingresos) o 'EXPENSE' (gastos).
        desde / hasta: fechas 'AAAA-MM-DD'; vacío = sin límite."""
        return _safe(listar_movimientos_text)(client, tipo, desde, hasta)

    @tool("balance_periodo")
    def balance_periodo(desde: str = "", hasta: str = "") -> str:
        """Ingresos, gastos, balance y gastos por categoría de un período.
        desde / hasta: fechas 'AAAA-MM-DD'; vacío = sin límite."""
        return _safe(balance_periodo_text)(client, desde, hasta)

    return [resumen_financiero, listar_movimientos, balance_periodo]
