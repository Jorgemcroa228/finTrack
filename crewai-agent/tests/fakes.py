"""Fake FinTrack client for tests: in-memory data, records every call."""

from fintrack_agent.api_client import SessionExpired


def tx(id, amount, date, category, description="x", type="EXPENSE"):
    return {"id": id, "description": description, "amount": amount, "type": type,
            "date": date, "category": {"id": id, "name": category}}


class FakeClient:
    def __init__(self, incomes=None, expenses=None, dashboard=None, expired=False):
        self.incomes = incomes or []
        self.expenses = expenses or []
        self._dashboard = dashboard or {}
        self.expired = expired
        self.calls = []

    def dashboard(self):
        self.calls.append(("dashboard",))
        self._check()
        return self._dashboard

    def transactions(self, tx_type, date_from=None, date_to=None):
        self.calls.append(("transactions", tx_type, date_from, date_to))
        self._check()
        items = self.incomes if tx_type == "INCOME" else self.expenses
        return [t for t in items
                if (not date_from or t["date"] >= date_from) and (not date_to or t["date"] <= date_to)]

    def _check(self):
        if self.expired:
            raise SessionExpired("Tu sesión venció: inicia sesión de nuevo.")
