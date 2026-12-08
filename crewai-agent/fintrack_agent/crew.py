"""The FinTrack crew: analyst -> advisor, sequential (spec 010).

Based on the workshop templates: sequential process (01_tasks_simple.py),
tools (04_tools.py) and structured output (05_tools_v2.py). No hierarchical
manager and no async tasks: for short Q&A they only add LLM calls and cost.
"""

from crewai import Agent, Crew, LLM, Process, Task

from .schemas import RespuestaFinanciera
from .tools import ToolState, make_tools

OFF_TOPIC_ANSWER = "Solo puedo responder preguntas sobre tus finanzas personales en FinTrack."
MAX_ITER = 5


def build_llm(model: str, api_key: str) -> LLM:
    return LLM(model=model, api_key=api_key, temperature=0.2)


def build_crew(client, llm, state: ToolState | None = None, verbose: bool = False) -> Crew:
    analista = Agent(
        role="Analista de datos financieros",
        goal="Reunir las cifras exactas de las finanzas personales del usuario que pide la pregunta",
        backstory=(
            "Trabajas con los datos reales del usuario en FinTrack. Nunca inventas números: "
            "solo usas valores que devuelven las herramientas, y eliges el período correcto "
            "a partir de la fecha de hoy."
        ),
        tools=make_tools(client, state),
        llm=llm,
        allow_delegation=False,
        max_iter=MAX_ITER,
        verbose=verbose,
    )
    asesor = Agent(
        role="Asesor de finanzas personales",
        goal="Responder la pregunta del usuario con sus cifras, de forma clara, breve y útil",
        backstory=(
            "Explicas finanzas personales a personas sin formación financiera, en español y en "
            "pesos colombianos. Puedes dar consejos generales de ahorro y presupuesto basados en "
            "los datos, pero nunca recomiendas productos financieros concretos (acciones, "
            "criptomonedas, bancos)."
        ),
        tools=[],
        llm=llm,
        allow_delegation=False,
        max_iter=MAX_ITER,
        verbose=verbose,
    )
    reunir = Task(
        description=(
            "Pregunta del usuario: «{pregunta}». Hoy es {hoy}.\n"
            "1. Si la pregunta NO trata de las finanzas personales del usuario (sus ingresos, "
            "gastos, categorías, balance, ahorro o presupuesto), NO uses ninguna herramienta y "
            "responde solo: FUERA_DE_TEMA.\n"
            "2. Si sí trata de sus finanzas, usa las herramientas para obtener las cifras exactas. "
            "Convierte expresiones como 'este mes' o 'noviembre' en fechas AAAA-MM-DD usando la "
            "fecha de hoy. Usa balance_periodo para totales de un período, listar_movimientos para "
            "el detalle y resumen_financiero para todo el historial.\n"
            "3. Si una herramienta dice que la sesión venció, detente y repórtalo."
        ),
        expected_output=(
            "FUERA_DE_TEMA, o una lista de cifras exactas con su concepto y período, indicando "
            "qué herramientas usaste."
        ),
        agent=analista,
    )
    responder = Task(
        description=(
            "Responde la pregunta «{pregunta}» usando SOLO las cifras del análisis previo.\n"
            f"- Si el análisis dice FUERA_DE_TEMA: respuesta = «{OFF_TOPIC_ANSWER}», "
            "fuera_de_tema = true, cifras y herramientas_usadas vacías.\n"
            "- Si la sesión venció: dilo en la respuesta, sin cifras.\n"
            "- Si no: respuesta breve en español, con montos en pesos colombianos (p. ej. "
            "$ 1.234.567,50); en cifras, cada valor usado con su concepto; en "
            "herramientas_usadas, los nombres de las herramientas del análisis."
        ),
        expected_output="Un objeto RespuestaFinanciera.",
        agent=asesor,
        context=[reunir],
        output_pydantic=RespuestaFinanciera,
    )
    return Crew(
        agents=[analista, asesor],
        tasks=[reunir, responder],
        process=Process.sequential,
        verbose=verbose,
    )
