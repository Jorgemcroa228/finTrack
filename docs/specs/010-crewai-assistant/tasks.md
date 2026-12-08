# Tasks 010 - CrewAI Assistant

Spec: `spec.md`. Plan: `plan.md`.
Una task a la vez. Marcar con [x] solo cuando sus pruebas pasan.

## Antes de empezar
- [x] T0. Preguntas abiertas: el usuario aprobó con "crealo"; se aplican las
      opciones por defecto (consola, Gemini, login en consola) y las
      dependencias (más el extra `crewai[google-genai]` para Gemini).

## Base
- [x] T1. Crear `crewai-agent/` con `.venv`, `requirements.txt` (versiones
      fijadas), `.gitignore`, `.env.example` y `config.py`.
      Prueba: `pytest` corre (0 pruebas) y `git check-ignore .env` lo ignora.
- [x] T2. `money.py`: suma con `Decimal` y formato COP.
      Prueba: `test_money.py`.

## Datos de FinTrack
- [x] T3. `api_client.py`: `login`, `dashboard`, `transactions`, errores
      `SessionExpired` / `FinTrackUnavailable`, token oculto en `repr`.
      Prueba: `test_api_client.py` (servidor HTTP local).
- [x] T4. `tools.py`: `resumen_financiero`, `listar_movimientos`,
      `balance_periodo` con `make_tools(client)`.
      Prueba: `test_tools.py` (cliente falso).

## Agentes
- [x] T5. `schemas.py`: `RespuestaFinanciera` y `Cifra`.
      Prueba: `test_schemas.py`.
- [x] T6. `crew.py`: analista + asesor, proceso secuencial, sin delegación,
      salida Pydantic, regla de solo finanzas personales.
      Prueba: `test_crew.py` (LLM falso, sin `kickoff`).
- [x] T7. `main.py`: login con `getpass`, una pregunta o modo conversación,
      `--verbose`, mensajes claros para sesión vencida y backend caído.
      Prueba: `test_main.py` (crew y cliente falsos).

## Cierre
- [x] T8. `README.md` del módulo y comandos en `AGENTS.md`.
- [x] T9. Suite completa `pytest` en verde (33 pruebas, 2026-12-08).
- [ ] T10. Verificación manual con backend local, usuario de prueba y
      `GEMINI_API_KEY` real (criterios 1 a 5 de `spec.md`).
      Pendiente: necesita que el usuario ponga su clave en
      `crewai-agent/.env`. Ya comprobado: sin clave da un mensaje claro;
      búsqueda de claves en los archivos: ninguna.
