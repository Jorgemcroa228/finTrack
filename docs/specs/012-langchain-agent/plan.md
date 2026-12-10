# Plan 012 - LangChain Agent

Spec: `spec.md`. Tasks: `tasks.md`.

## Estructura
```
ai-agent/
  .gitignore            # .env, .venv/, __pycache__/, .pytest_cache/
  .env.example          # solo marcadores, sin valores reales
  requirements.txt      # versiones fijas
  pytest.ini
  README.md
  app/
    __init__.py
    config.py           # GEMINI_API_KEY, MODEL, FINTRACK_API_URL, CORS_ALLOWED_ORIGIN
    money.py            # copiado de crewai-agent (Decimal y formato COP)
    schemas.py          # RespuestaFinanciera, Cifra, ChatRequest
    api_client.py       # copiado de crewai-agent, sin login (el token llega por header)
    tools.py            # 3 herramientas @tool de LangChain, creadas por petición
    agent.py            # build_agent(config, client) y ask(agent, pregunta)
    main.py             # FastAPI: POST /chat, GET /health, CORS, manejo de errores
  tests/
    fakes.py            # FakeFinTrackClient y agente falso
    test_config.py
    test_money.py
    test_api_client.py
    test_tools.py
    test_agent.py
    test_main.py
```

## Diseño
- **Reutilizar lo que funciona:** `money.py`, `schemas.py` y `api_client.py`
  vienen de `crewai-agent/` con sus pruebas. `api_client` pierde `login`
  (ya no hace falta: el servicio recibe el JWT en el header).
- **Herramientas por petición:** `make_tools(client)` devuelve las tres
  herramientas con el cliente del usuario cerrado en ellas. Así cada
  petición usa su propio token y no se comparte estado entre usuarios.
  La lógica de cálculo (fechas, totales por categoría, texto en español) se
  mantiene de `crewai-agent/fintrack_agent/tools.py`.
- **Errores de herramientas:** `SessionExpired` se deja propagar (LangChain no
  la convierte en texto si `handle_tool_error` está desactivado), así la API
  devuelve 401. `FinTrackUnavailable` también se propaga → 502. Errores de
  entrada (fecha inválida) se devuelven como texto para que el modelo corrija.
- **Agente:** `langchain.agents.create_agent` con
  `ChatGoogleGenerativeAI(model=MODEL, temperature=0)`, las herramientas, el
  prompt de sistema (reglas de la spec, fecha de hoy incluida para que
  entienda "este mes") y `response_format=RespuestaFinanciera`.
- **API:** `get_agent_runner` es una dependencia de FastAPI, para que las
  pruebas la sustituyan por un agente falso. El token se lee de
  `Authorization: Bearer …`; nunca se registra en logs.

## Pruebas
### Unitarias (`pytest`, sin Gemini ni backend reales)
| Archivo | Qué prueba |
|---------|-----------|
| `test_config.py` | Falta de clave → error claro; valores por defecto; URL inválida; la clave no sale en `repr`. |
| `test_money.py` | Suma con `Decimal` y formato `$ 1.234.567,50` (copiadas de la spec 010). |
| `test_api_client.py` | Servidor HTTP local falso: envía el Bearer, 401 → `SessionExpired`, 500 / sin conexión → `FinTrackUnavailable`, token oculto en `repr`. |
| `test_tools.py` | Con cliente falso: resumen, movimientos (máx. 50), balance y gastos por categoría; fechas inválidas devuelven texto; `SessionExpired` se propaga. |
| `test_agent.py` | `build_agent` arma el agente con las 3 herramientas y el `response_format`; con un modelo falso de LangChain (`GenericFakeChatModel` con llamadas a herramientas) devuelve `RespuestaFinanciera`; una pregunta fuera de tema no llama al cliente. |
| `test_main.py` | `TestClient`: `/health` 200; sin token 401; pregunta vacía o > 500 caracteres 400; agente falso → 200 con la forma de `RespuestaFinanciera`; `SessionExpired` → 401; `FinTrackUnavailable` → 502; CORS solo para el origen configurado. |

### Manuales (con backend local y `GEMINI_API_KEY` real)
1. `uvicorn app.main:app --port 8000` y `GET /health`.
2. Iniciar sesión en la web, copiar el token y hacer `POST /chat` con:
   - "¿Cuál es mi balance de este mes?" → cifra igual a la del dashboard.
   - "¿Cuánto gasté en Alimentación en noviembre?" → cifra correcta.
   - "¿Qué tiempo hace hoy?" → `fuera_de_tema: true`.
   - Token inventado → 401.
3. `git grep` de la clave y de "AQ." / "AIza" sin resultados.
