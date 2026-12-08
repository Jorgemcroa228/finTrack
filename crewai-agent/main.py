"""FinTrack personal-finance assistant on the command line (spec 010).

    python main.py "¿Cuánto gasté este mes?"     one question
    python main.py                                conversation (empty line to quit)
    python main.py --verbose "..."                show the agents' reasoning
"""

import os

# No anonymous usage data to CrewAI: only Gemini and the FinTrack backend are called.
os.environ.setdefault("CREWAI_DISABLE_TELEMETRY", "true")
os.environ.setdefault("OTEL_SDK_DISABLED", "true")

import argparse  # noqa: E402
import getpass  # noqa: E402
import sys  # noqa: E402
from datetime import date  # noqa: E402
from pathlib import Path  # noqa: E402
from typing import Callable  # noqa: E402

from dotenv import load_dotenv  # noqa: E402

from fintrack_agent.api_client import (  # noqa: E402
    FinTrackClient,
    FinTrackUnavailable,
    InvalidCredentials,
    SessionExpired,
)
from fintrack_agent.config import ConfigError, load_config  # noqa: E402
from fintrack_agent.crew import build_crew, build_llm  # noqa: E402
from fintrack_agent.money import format_cop  # noqa: E402
from fintrack_agent.schemas import RespuestaFinanciera  # noqa: E402
from fintrack_agent.tools import ToolState  # noqa: E402

SESSION_EXPIRED = "Tu sesión venció: vuelve a ejecutar el asistente e inicia sesión de nuevo."
AI_UNAVAILABLE = "El asistente no está disponible en este momento. Inténtalo más tarde."


def ask(question: str, client, llm, verbose: bool = False, crew_factory=build_crew, today: date | None = None):
    """Runs the crew for one question. Returns (answer or None, session_expired)."""
    state = ToolState()
    crew = crew_factory(client, llm, state=state, verbose=verbose)
    result = crew.kickoff(inputs={"pregunta": question, "hoy": (today or date.today()).isoformat()})
    answer = getattr(result, "pydantic", None)
    if answer is None:
        answer = RespuestaFinanciera(respuesta=str(getattr(result, "raw", result)))
    return answer, state.session_expired


def render(answer: RespuestaFinanciera) -> str:
    lines = [answer.respuesta]
    if answer.cifras:
        lines.append("")
        lines.append("Cifras usadas:")
        lines += [f"  - {c.concepto}: {format_cop(c.valor)}" for c in answer.cifras]
    return "\n".join(lines)


def run(
    argv: list[str] | None = None,
    env: dict[str, str] | None = None,
    input_fn: Callable[[str], str] = input,
    getpass_fn: Callable[[str], str] = getpass.getpass,
    client_factory=FinTrackClient,
    llm_factory=build_llm,
    crew_factory=build_crew,
    out=print,
) -> int:
    parser = argparse.ArgumentParser(description="Asistente de finanzas personales de FinTrack (CrewAI).")
    parser.add_argument("pregunta", nargs="*", help="Pregunta; sin ella se abre una conversación.")
    parser.add_argument("--verbose", action="store_true", help="Muestra el razonamiento de los agentes.")
    args = parser.parse_args(argv)

    try:
        config = load_config(env)
    except ConfigError as ex:
        out(str(ex))
        return 2

    client = client_factory(config.api_url)
    try:
        email = input_fn("Correo de FinTrack: ").strip()
        name = client.login(email, getpass_fn("Contraseña (no se muestra): "))
    except InvalidCredentials as ex:
        out(str(ex))
        return 1
    except FinTrackUnavailable as ex:
        out(str(ex))
        return 1
    out(f"Hola{', ' + name if name else ''}. Pregúntame por tus finanzas personales.")

    llm = llm_factory(config.model, config.gemini_api_key)
    questions = [" ".join(args.pregunta)] if args.pregunta else None
    while True:
        question = questions.pop(0) if questions is not None else input_fn("\nTú: ").strip()
        if not question:
            return 0
        try:
            answer, expired = ask(question, client, llm, args.verbose, crew_factory)
        except SessionExpired:
            expired, answer = True, None
        except Exception:  # LLM/provider errors: never show a stack trace or a key
            out(AI_UNAVAILABLE)
            if questions is not None:
                return 1
            continue
        if expired:
            out(SESSION_EXPIRED)
            return 1
        out(("" if questions is not None else "\nAsistente: ") + render(answer))
        if questions is not None:
            return 0


if __name__ == "__main__":
    load_dotenv(Path(__file__).with_name(".env"))
    sys.exit(run())
