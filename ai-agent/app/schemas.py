"""Request and structured answer of the agent (same answer shape as spec 010)."""

from decimal import Decimal

from pydantic import BaseModel, Field, field_validator

MAX_QUESTION_LENGTH = 500


class Cifra(BaseModel):
    concepto: str = Field(description="Qué es la cifra, p. ej. 'Gastos en Alimentación, noviembre 2026'")
    valor: Decimal = Field(description="Valor numérico exacto en pesos colombianos, sin formato")


class RespuestaFinanciera(BaseModel):
    respuesta: str = Field(description="Respuesta para el usuario, en español, clara y breve")
    cifras: list[Cifra] = Field(default_factory=list, description="Cifras usadas, tomadas de las herramientas")
    herramientas_usadas: list[str] = Field(default_factory=list, description="Nombres de las herramientas usadas")
    fuera_de_tema: bool = Field(default=False, description="True si la pregunta no es de finanzas personales")


class ChatRequest(BaseModel):
    pregunta: str

    @field_validator("pregunta")
    @classmethod
    def _not_blank_nor_too_long(cls, value: str) -> str:
        value = value.strip()
        if not value:
            raise ValueError("La pregunta no puede estar vacía.")
        if len(value) > MAX_QUESTION_LENGTH:
            raise ValueError(f"La pregunta no puede tener más de {MAX_QUESTION_LENGTH} caracteres.")
        return value
