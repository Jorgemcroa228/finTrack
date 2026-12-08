from crewai import Process

from fintrack_agent.crew import OFF_TOPIC_ANSWER, build_crew, build_llm
from fintrack_agent.schemas import RespuestaFinanciera

from .fakes import FakeClient


def crew():
    # A real LLM object with a dummy key: nothing is called because kickoff never runs.
    return build_crew(FakeClient(), build_llm("gemini/gemini-2.5-flash", "test-key"))


def test_two_agents_two_tasks_in_sequence():
    c = crew()

    assert c.process == Process.sequential
    assert [a.role for a in c.agents] == ["Analista de datos financieros", "Asesor de finanzas personales"]
    assert [t.agent.role for t in c.tasks] == [a.role for a in c.agents]
    assert c.tasks[1].context == [c.tasks[0]]


def test_no_delegation_and_tools_only_for_the_analyst():
    analista, asesor = crew().agents

    assert analista.allow_delegation is False and asesor.allow_delegation is False
    assert {t.name for t in analista.tools} == {"resumen_financiero", "listar_movimientos", "balance_periodo"}
    assert asesor.tools == []


def test_structured_output_and_personal_finance_only_rule():
    reunir, responder = crew().tasks

    assert responder.output_pydantic is RespuestaFinanciera
    assert "FUERA_DE_TEMA" in reunir.description
    assert "{pregunta}" in reunir.description and "{hoy}" in reunir.description
    assert OFF_TOPIC_ANSWER in responder.description
