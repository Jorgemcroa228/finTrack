import json
import threading
from http.server import BaseHTTPRequestHandler, HTTPServer
from urllib.parse import parse_qs, urlparse

import pytest

from fintrack_agent.api_client import (
    FinTrackClient,
    FinTrackUnavailable,
    InvalidCredentials,
    SessionExpired,
)

TOKEN = "header.payload.signature"


class FakeApi(BaseHTTPRequestHandler):
    """Tiny FinTrack stand-in: records requests and answers by path."""

    requests: list[dict] = []

    def log_message(self, *args):  # keep test output clean
        pass

    def _send(self, status: int, payload) -> None:
        body = json.dumps(payload).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        url = urlparse(self.path)
        FakeApi.requests.append({"method": "GET", "path": url.path, "query": parse_qs(url.query),
                                 "auth": self.headers.get("Authorization")})
        if self.headers.get("Authorization") != f"Bearer {TOKEN}":
            return self._send(401, {"message": "unauthorized"})
        if url.path == "/api/dashboard":
            return self._send(200, {"totalIncome": 100, "totalExpense": 40, "balance": 60})
        if url.path == "/api/transactions":
            return self._send(200, [{"id": 1, "amount": 40}])
        return self._send(500, {"message": "boom"})

    def do_POST(self):
        length = int(self.headers.get("Content-Length", 0))
        body = json.loads(self.rfile.read(length))
        FakeApi.requests.append({"method": "POST", "path": self.path, "body": body})
        if body == {"email": "ana@mail.com", "password": "password1"}:
            return self._send(200, {"token": TOKEN, "user": {"name": "Ana"}})
        return self._send(401, {"message": "bad credentials"})


@pytest.fixture
def api_url():
    FakeApi.requests = []
    server = HTTPServer(("127.0.0.1", 0), FakeApi)
    thread = threading.Thread(target=server.serve_forever, daemon=True)
    thread.start()
    yield f"http://127.0.0.1:{server.server_port}/api"
    server.shutdown()


def test_login_keeps_the_token_and_returns_the_name(api_url):
    client = FinTrackClient(api_url)

    assert client.login("ana@mail.com", "password1") == "Ana"
    assert client.has_session
    assert FakeApi.requests[0]["path"] == "/api/auth/login"


def test_wrong_credentials(api_url):
    with pytest.raises(InvalidCredentials):
        FinTrackClient(api_url).login("ana@mail.com", "wrong")


def test_sends_the_bearer_token_and_the_query(api_url):
    client = FinTrackClient(api_url, token=TOKEN)

    assert client.dashboard()["balance"] == 60
    client.transactions("EXPENSE", "2026-11-01", "2026-11-30")

    tx = FakeApi.requests[-1]
    assert tx["auth"] == f"Bearer {TOKEN}"
    assert tx["query"] == {"type": ["EXPENSE"], "from": ["2026-11-01"], "to": ["2026-11-30"]}


def test_omits_empty_dates(api_url):
    FinTrackClient(api_url, token=TOKEN).transactions("INCOME")

    assert FakeApi.requests[-1]["query"] == {"type": ["INCOME"]}


def test_401_means_session_expired(api_url):
    with pytest.raises(SessionExpired):
        FinTrackClient(api_url, token="expired").dashboard()


def test_no_session_does_not_call_the_api(api_url):
    with pytest.raises(SessionExpired):
        FinTrackClient(api_url).dashboard()
    assert FakeApi.requests == []


def test_backend_down_is_unavailable():
    with pytest.raises(FinTrackUnavailable):
        FinTrackClient("http://127.0.0.1:9/api", token=TOKEN, timeout=1).dashboard()


def test_repr_never_shows_the_token():
    assert TOKEN not in repr(FinTrackClient("http://x/api", token=TOKEN))
