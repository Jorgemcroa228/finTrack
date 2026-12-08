from datetime import date
from decimal import Decimal

import main
from fintrack_agent.api_client import FinTrackUnavailable, InvalidCredentials
from fintrack_agent.schemas import Cifra, RespuestaFinanciera

ENV = {"GEMINI_API_KEY": "test-key"}


class FakeLoginClient:
    def __init__(self, api_url, fail=None):
        self.api_url = api_url
        self.fail = fail
        self.logged = None

    def login(self, email, password):
        if self.fail:
            raise self.fail
        self.logged = (email, password)
        return "Ana"


class FakeResult:
    def __init__(self, pydantic):
        self.pydantic = pydantic
        self.raw = "raw"


class FakeCrew:
    """Records the kickoff inputs and returns a canned answer."""

    def __init__(self, answer=None, expire=False, error=None):
        self.answer, self.expire, self.error = answer, expire, error
        self.inputs = []

    def factory(self, client, llm, state=None, verbose=False):
        self.state = state
        return self

    def kickoff(self, inputs):
        self.inputs.append(inputs)
        if self.error:
            raise self.error
        if self.expire:
            self.state.session_expired = True
        return FakeResult(self.answer)


def run_with(crew, argv, answers=(), client_factory=FakeLoginClient):
    printed, prompts = [], list(answers)
    code = main.run(
        argv=argv,
        env=ENV,
        input_fn=lambda _: prompts.pop(0),
        getpass_fn=lambda _: "password1",
        client_factory=client_factory,
        llm_factory=lambda model, key: object(),
        crew_factory=crew.factory,
        out=printed.append,
    )
    return code, "\n".join(printed)


def test_one_question_prints_the_answer_and_the_figures():
    crew = FakeCrew(RespuestaFinanciera(
        respuesta="Este mes gastaste $ 700,00.",
        cifras=[Cifra(concepto="Gastos de diciembre", valor=Decimal("700"))],
    ))

    code, output = run_with(crew, ["¿Cuánto", "gasté?"], answers=["ana@mail.com"])

    assert code == 0
    assert "Hola, Ana." in output
    assert "Este mes gastaste $ 700,00." in output
    assert "Gastos de diciembre: $ 700,00" in output
    assert crew.inputs[0]["pregunta"] == "¿Cuánto gasté?"
    assert crew.inputs[0]["hoy"] == date.today().isoformat()


def test_conversation_until_an_empty_line():
    crew = FakeCrew(RespuestaFinanciera(respuesta="ok"))

    code, _ = run_with(crew, [], answers=["ana@mail.com", "pregunta 1", "pregunta 2", ""])

    assert code == 0
    assert [i["pregunta"] for i in crew.inputs] == ["pregunta 1", "pregunta 2"]


def test_missing_key_stops_before_login():
    printed = []
    code = main.run(argv=["x"], env={}, out=printed.append)

    assert code == 2 and "GEMINI_API_KEY" in printed[0]


def test_wrong_credentials_and_backend_down():
    for error, text in [(InvalidCredentials("Correo o contraseña incorrectos."), "incorrectos"),
                        (FinTrackUnavailable("No se pudo conectar"), "No se pudo conectar")]:
        code, output = run_with(FakeCrew(), ["x"], answers=["a@b.co"],
                                client_factory=lambda url, e=error: FakeLoginClient(url, fail=e))
        assert code == 1 and text in output


def test_expired_session_asks_to_log_in_again():
    code, output = run_with(FakeCrew(RespuestaFinanciera(respuesta="x"), expire=True), ["x"], answers=["a@b.co"])

    assert code == 1 and main.SESSION_EXPIRED in output


def test_ai_errors_never_leak_details():
    code, output = run_with(FakeCrew(error=RuntimeError("401 API key test-key invalid")), ["x"], answers=["a@b.co"])

    assert code == 1
    assert main.AI_UNAVAILABLE in output
    assert "test-key" not in output
