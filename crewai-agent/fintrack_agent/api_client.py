"""Minimal read-only client for the FinTrack REST API (standard library only).

Every request carries the user's JWT, so the backend keeps enforcing that each
user only sees their own data. The token is never printed.
"""

import json
import urllib.error
import urllib.parse
import urllib.request
from typing import Any

TIMEOUT_SECONDS = 10


class FinTrackError(Exception):
    """Base error for the FinTrack API."""


class InvalidCredentials(FinTrackError):
    """Wrong email or password on login."""


class SessionExpired(FinTrackError):
    """The token is missing, invalid or expired (HTTP 401)."""


class FinTrackUnavailable(FinTrackError):
    """The backend did not answer or answered with an unexpected error."""


class FinTrackClient:
    def __init__(self, api_url: str, token: str | None = None, timeout: float = TIMEOUT_SECONDS):
        self._api_url = api_url.rstrip("/")
        self._token = token
        self._timeout = timeout

    def __repr__(self) -> str:
        state = "con sesión" if self._token else "sin sesión"
        return f"FinTrackClient({self._api_url!r}, {state})"

    @property
    def has_session(self) -> bool:
        return bool(self._token)

    def login(self, email: str, password: str) -> str:
        """Logs in and keeps the token in memory. Returns the user's name."""
        try:
            data = self._request("POST", "/auth/login", body={"email": email, "password": password}, auth=False)
        except SessionExpired as ex:
            raise InvalidCredentials("Correo o contraseña incorrectos.") from ex
        self._token = data["token"]
        return (data.get("user") or {}).get("name", "")

    def dashboard(self) -> dict[str, Any]:
        return self._request("GET", "/dashboard")

    def transactions(self, tx_type: str, date_from: str | None = None, date_to: str | None = None) -> list[dict]:
        params = {"type": tx_type}
        if date_from:
            params["from"] = date_from
        if date_to:
            params["to"] = date_to
        return self._request("GET", "/transactions?" + urllib.parse.urlencode(params))

    def _request(self, method: str, path: str, body: dict | None = None, auth: bool = True) -> Any:
        headers = {"Accept": "application/json"}
        data = None
        if body is not None:
            headers["Content-Type"] = "application/json"
            data = json.dumps(body).encode("utf-8")
        if auth:
            if not self._token:
                raise SessionExpired("No has iniciado sesión.")
            headers["Authorization"] = f"Bearer {self._token}"
        request = urllib.request.Request(self._api_url + path, data=data, headers=headers, method=method)
        try:
            with urllib.request.urlopen(request, timeout=self._timeout) as response:
                raw = response.read()
        except urllib.error.HTTPError as ex:
            if ex.code == 401:
                raise SessionExpired("Tu sesión venció: inicia sesión de nuevo.") from None
            raise FinTrackUnavailable(f"FinTrack respondió con un error ({ex.code}).") from None
        except (urllib.error.URLError, TimeoutError, OSError):
            raise FinTrackUnavailable("No se pudo conectar con FinTrack. ¿Está encendido el backend?") from None
        return json.loads(raw) if raw else None
