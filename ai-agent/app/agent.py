"""LangChain agent with Gemini that answers only personal-finance questions (spec 012).

One tool-calling agent (`create_agent`): it reads the user's data with the
read-only tools and returns a `RespuestaFinanciera` (structured output).
"""

from datetime import date

from langchain.agents import create_agent
from langchain.agents.structured_output import ToolStrategy
from langchain_core.language_models import BaseChatModel
from langchain_core.messages import ToolMessage
from langchain_google_genai import ChatGoogleGenerativeAI

from .config import Config
from .schemas import RespuestaFinanciera
from .tools import make_tools

OFF_TOPIC_ANSWER = "Solo puedo responder preguntas sobre tus finanzas personales en FinTrack."

SYSTEM_PROMPT = """Eres el asistente de finanzas personales de FinTrack. Hoy es {today}.

Reglas:
1. Solo respondes preguntas sobre las finanzas personales del usuario en FinTrack
   (ingresos, gastos, categorías, balance, ahorro, presupuesto).
2. Si la pregunta es de otro tema, NO uses herramientas y responde exactamente:
   "{off_topic}" con fuera_de_tema = true.
3. Para cualquier cifra usa las herramientas. Nunca inventes ni estimes números.
   Para "este mes", "noviembre", etc., calcula las fechas AAAA-MM-DD a partir de hoy.
4. Responde en español, claro y breve, con montos en pesos colombianos con el
   formato $ 1.234.567,50.
5. Puedes dar consejos generales de ahorro o presupuesto basados en sus datos,
   pero nunca recomiendes productos financieros concretos (acciones,
   criptomonedas, bancos).
6. En `cifras` pon cada cifra que uses en la respuesta, con su valor exacto
   sin formato (p. ej. 1500.50)."""


def system_prompt(today: date | None = None) -> str:
    return SYSTEM_PROMPT.format(today=(today or date.today()).isoformat(), off_topic=OFF_TOPIC_ANSWER)


def build_model(config: Config) -> BaseChatModel:
    return ChatGoogleGenerativeAI(model=config.model, google_api_key=config.gemini_api_key, temperature=0)


def build_agent(model: BaseChatModel, client, today: date | None = None):
    """The agent for one request: tools bound to that user's client."""
    return create_agent(
        model,
        tools=make_tools(client),
        system_prompt=system_prompt(today),
        response_format=ToolStrategy(RespuestaFinanciera),
    )


def ask(agent, pregunta: str) -> RespuestaFinanciera:
    """Runs the agent. `SessionExpired` / `FinTrackUnavailable` from the tools propagate."""
    result = agent.invoke({"messages": [{"role": "user", "content": pregunta}]})
    answer: RespuestaFinanciera = result["structured_response"]
    # The tools really called, not the ones the model says it used.
    used = [m.name for m in result["messages"] if isinstance(m, ToolMessage) and m.name]
    used = [name for name in dict.fromkeys(used) if name != RespuestaFinanciera.__name__]
    return answer.model_copy(update={"herramientas_usadas": used})
