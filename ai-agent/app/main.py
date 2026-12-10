"""FastAPI service for the FinTrack agent (spec 012).

Run: uvicorn app.main:create_app --factory --port 8000

POST /chat with the user's FinTrack JWT in `Authorization: Bearer ...`. The token
is only used during the request to call the FinTrack API; it is never stored
nor logged.
"""

import logging
from collections.abc import Callable

from dotenv import load_dotenv
from fastapi import Depends, FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer

from .agent import ask, build_agent, build_model
from .api_client import FinTrackClient, FinTrackUnavailable, SessionExpired
from .config import Config, load_config
from .schemas import ChatRequest, RespuestaFinanciera

log = logging.getLogger("fintrack.agent")

# (token, pregunta) -> answer
Runner = Callable[[str, str], RespuestaFinanciera]

NO_SESSION = "Inicia sesión en FinTrack para usar el asistente."
EXPIRED = "Tu sesión venció: inicia sesión de nuevo."
UNAVAILABLE = "El asistente no está disponible en este momento. Intenta de nuevo más tarde."


def gemini_runner(config: Config) -> Runner:
    model = build_model(config)

    def run(token: str, pregunta: str) -> RespuestaFinanciera:
        client = FinTrackClient(config.api_url, token)
        return ask(build_agent(model, client), pregunta)

    return run


def create_app(config: Config | None = None, runner: Runner | None = None) -> FastAPI:
    if config is None:
        load_dotenv()
        config = load_config()
    runner = runner or gemini_runner(config)

    app = FastAPI(title="FinTrack AI Agent", version="1.0.0")
    app.add_middleware(
        CORSMiddleware,
        allow_origins=[config.cors_origin],
        allow_methods=["GET", "POST"],
        allow_headers=["Authorization", "Content-Type"],
    )
    bearer = HTTPBearer(auto_error=False)

    @app.exception_handler(RequestValidationError)
    async def bad_request(_: Request, ex: RequestValidationError) -> JSONResponse:
        messages = [str(e.get("ctx", {}).get("error") or e.get("msg")) for e in ex.errors()]
        return JSONResponse(status_code=400, content={"detail": "; ".join(messages) or "Petición inválida."})

    @app.get("/health")
    def health() -> dict[str, str]:
        return {"status": "ok"}

    @app.post("/chat", response_model=RespuestaFinanciera)
    def chat(body: ChatRequest, credentials: HTTPAuthorizationCredentials | None = Depends(bearer)):
        if credentials is None or not credentials.credentials.strip():
            return JSONResponse(status_code=401, content={"detail": NO_SESSION})
        try:
            return runner(credentials.credentials.strip(), body.pregunta)
        except SessionExpired:
            return JSONResponse(status_code=401, content={"detail": EXPIRED})
        except FinTrackUnavailable as ex:
            log.warning("FinTrack unavailable: %s", ex)
            return JSONResponse(status_code=502, content={"detail": UNAVAILABLE})
        except Exception as ex:  # Gemini / LangChain errors: no technical details to the user
            log.exception("Agent failed (%s)", type(ex).__name__)
            return JSONResponse(status_code=502, content={"detail": UNAVAILABLE})

    return app
