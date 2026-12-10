"""Minimal read-only client for the FinTrack REST API (standard library only).

Every request carries the user's JWT, received by the service in the
Authorization header, so the backend keeps enforcing that each user only sees
their own data. The token is never printed.
"""

import json
import urllib.error
import urllib.parse
import urllib.request
from typing import Any

TIMEOUT_SECONDS = 10


class FinTrackError(Exception):
    """Base error for the FinTrack API."""


class SessionExpired(FinTrackError):
    """The token is missing, invalid or expired (HTTP 401)."""


class FinTrackUnavailable(FinTrackError):
    """The backend did not answer or answered with an unexpected error."""


class FinTrackClient:
    def __init__(self, api_url: str, token: str, timeout: float = TIMEOUT_SECONDS):
        self._api_url = api_url.rstrip("/")
        self._token = token
        self._timeout = timeout

    def __repr__(self) -> str:
        state = "con sesión" if self._token else "sin sesión"
        return f"FinTrackClient({self._api_url!r}, {state})"

    def dashboard(self) -> dict[str, Any]:
        return self._get("/dashboard")

    def transactions(self, tx_type: str, date_from: str | None = None, date_to: str | None = None) -> list[dict]:
        params = {"type": tx_type}
        if date_from:
            params["from"] = date_from
        if date_to:
            params["to"] = date_to
        return self._get("/transactions?" + urllib.parse.urlencode(params))

    def _get(self, path: str) -> Any:
        if not self._token:
            raise SessionExpired("No has iniciado sesión.")
        headers = {"Accept": "application/json", "Authorization": f"Bearer {self._token}"}
        request = urllib.request.Request(self._api_url + path, headers=headers, method="GET")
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
