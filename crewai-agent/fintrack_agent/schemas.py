"""Structured answer of the crew (output_pydantic, like 05_tools_v2.py)."""

from decimal import Decimal

from pydantic import BaseModel, Field


class Cifra(BaseModel):
    concepto: str = Field(description="Qué es la cifra, p. ej. 'Gastos en Alimentación, noviembre 2026'")
    valor: Decimal = Field(description="Valor numérico exacto en pesos colombianos, sin formato")


class RespuestaFinanciera(BaseModel):
    respuesta: str = Field(description="Respuesta para el usuario, en español, clara y breve")
    cifras: list[Cifra] = Field(default_factory=list, description="Cifras usadas, tomadas de las herramientas")
    herramientas_usadas: list[str] = Field(default_factory=list, description="Nombres de las herramientas usadas")
    fuera_de_tema: bool = Field(default=False, description="True si la pregunta no es de finanzas personales")
