from decimal import Decimal

from fintrack_agent.money import format_cop, to_decimal, total


def test_total_has_no_float_rounding_errors():
    assert total([0.1, 0.2, "0.3"]) == Decimal("0.6")
    assert total([]) == Decimal("0")


def test_to_decimal_keeps_the_exact_value():
    assert to_decimal(120.5) == Decimal("120.5")
    assert to_decimal("1500000.00") == Decimal("1500000.00")


def test_format_cop_like_the_web_app():
    assert format_cop("1234567.5") == "$ 1.234.567,50"
    assert format_cop(0) == "$ 0,00"
    assert format_cop("-1234") == "-$ 1.234,00"
    assert format_cop("999.995") == "$ 1.000,00"
