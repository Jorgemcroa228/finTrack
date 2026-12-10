# Tasks 012 - LangChain Agent

Spec: `spec.md`. Plan: `plan.md`.
Una task a la vez. Marcar con [x] solo cuando sus pruebas pasan.

## Antes de empezar
- [x] T0. Preguntas abiertas resueltas (2026-12-09): `ai-agent/` nueva y borrar
      `crewai-agent/`; solo el servicio; dependencias aprobadas.

## Base
- [x] T1. Crear `ai-agent/` con `.venv`, `requirements.txt` (versiones fijas),
      `.gitignore`, `.env.example` (solo marcadores) y `pytest.ini`.
      Prueba: `pytest` corre y `git check-ignore ai-agent/.env` lo ignora.
- [x] T2. `config.py`. Prueba: `test_config.py`.
- [x] T3. `money.py` y `schemas.py` (desde `crewai-agent`, más `ChatRequest`).
      Prueba: `test_money.py` y validación de `ChatRequest`.

## Datos de FinTrack
- [x] T4. `api_client.py` sin `login`. Prueba: `test_api_client.py`.
- [x] T5. `tools.py` con `@tool` de LangChain y `make_tools(client)`.
      Prueba: `test_tools.py`.

## Agente y API
- [x] T6. `agent.py`: `build_agent` y `ask`. Prueba: `test_agent.py`.
- [x] T7. `main.py`: `POST /chat`, `GET /health`, errores y CORS.
      Prueba: `test_main.py`.

## Cierre
- [x] T8. `README.md` de `ai-agent/` y AGENTS.md con los comandos nuevos.
- [x] T9. Borrar `crewai-agent/` (incluida su `.venv`) y actualizar
      `docs/tech-stack.md` y `docs/product.md`.
      Prueba: `pytest` de `ai-agent/` sigue en verde.
- [ ] T10. Verificación manual (lista de `plan.md` → Pruebas → Manuales).
      Avance (2026-12-09): el servicio arranca con uvicorn; `/health` 200 y
      `POST /chat` sin token 401. Falta probar con Gemini real: el backend no
      arrancó en esta sesión porque necesita la contraseña de MySQL de
      `fintrack_app` (variable de entorno del usuario).
