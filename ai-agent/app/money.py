"""Money helpers: always Decimal, formatted as Colombian pesos."""

from decimal import Decimal, ROUND_HALF_UP
from typing import Iterable


def to_decimal(value: object) -> Decimal:
    """Converts an API amount (number or string) to Decimal without float rounding."""
    return Decimal(str(value))


def total(values: Iterable[object]) -> Decimal:
    return sum((to_decimal(v) for v in values), Decimal("0"))


def format_cop(value: object) -> str:
    """Formats like the web app (es-CO): $ 1.234.567,50 (negative: -$ 1.234,00)."""
    amount = to_decimal(value).quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)
    sign = "-" if amount < 0 else ""
    integer, decimals = f"{abs(amount):.2f}".split(".")
    grouped = f"{int(integer):,}".replace(",", ".")
    return f"{sign}$ {grouped},{decimals}"
