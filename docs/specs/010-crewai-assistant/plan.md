# Plan 010 - CrewAI Assistant

Spec: `spec.md`. Tasks: `tasks.md`.

## Resumen
Módulo Python nuevo en `crewai-agent/`, independiente del backend Java:
1. Cliente HTTP mínimo para la API de FinTrack (con el JWT del usuario).
2. Tres herramientas `@tool` de solo lectura.
3. Crew secuencial de dos agentes con salida Pydantic.
4. Script de consola `main.py`.
5. Pruebas con `pytest` que no llaman a la IA ni al backend reales.

No cambia `backend/`, `frontend/` ni `cloudflare-worker/`.

## Archivos
| Archivo | Contenido |
|---------|-----------|
| `crewai-agent/requirements.txt` | `crewai[google-genai]==1.15.50`, `google-genai==1.65.0`, `python-dotenv==1.2.4`, `pytest==9.2.0` |
| `crewai-agent/.env.example` | `GEMINI_API_KEY=`, `MODEL=gemini/gemini-2.5-flash`, `FINTRACK_API_URL=http://localhost:3000/api` (sin valores reales) |
| `crewai-agent/.gitignore` | `.env`, `.venv/`, `__pycache__/`, `.pytest_cache/` |
| `crewai-agent/README.md` | Instalación, configuración y uso, en español |
| `crewai-agent/fintrack_agent/config.py` | Lee y valida las variables de entorno |
| `crewai-agent/fintrack_agent/api_client.py` | `FinTrackClient`: `login`, `dashboard`, `transactions`; errores claros |
| `crewai-agent/fintrack_agent/money.py` | `Decimal`, suma y formato COP (`$ 1.234,50`) |
| `crewai-agent/fintrack_agent/tools.py` | `resumen_financiero`, `listar_movimientos`, `balance_periodo` |
| `crewai-agent/fintrack_agent/schemas.py` | `RespuestaFinanciera`, `Cifra` (Pydantic) |
| `crewai-agent/fintrack_agent/crew.py` | `build_crew(client, llm)`: agentes, tasks y Crew |
| `crewai-agent/main.py` | Consola: inicia sesión, recibe la pregunta, imprime la respuesta |
| `crewai-agent/tests/…` | Pruebas (ver Pruebas) |
| `AGENTS.md` | Comandos del agente: instalar, ejecutar y probar |

## Diseño
### Cliente HTTP (`api_client.py`)
- Solo biblioteca estándar (`urllib.request`, `json`), para no sumar
  dependencias. Tiempo de espera de 10 s.
- `login(email, password)` → `POST /auth/login` → guarda el token en memoria.
- `dashboard()` → `GET /dashboard`.
- `transactions(tipo, desde, hasta)` → `GET /transactions?type=&from=&to=`.
- Cabecera `Authorization: Bearer <token>`. El token nunca se imprime: el
  `__repr__` del cliente lo oculta.
- 401 → `SessionExpired` ("Tu sesión venció: inicia sesión de nuevo").
  Otros errores o sin conexión → `FinTrackUnavailable`.

### Herramientas (`tools.py`)
- Se crean con una fábrica `make_tools(client)` para que cada herramienta use
  el cliente con la sesión del usuario (y en las pruebas, un cliente falso).
- `listar_movimientos(tipo: "INCOME"|"EXPENSE", desde: "YYYY-MM-DD"|"",
  hasta: …)`: valida tipo y fechas; devuelve como máximo 50 movimientos (los
  más recientes) en texto compacto: fecha, descripción, categoría, valor.
- `balance_periodo(desde, hasta)`: pide ingresos y gastos del período, suma
  con `Decimal`, agrupa gastos por categoría y devuelve un texto con los
  totales y la lista por categoría.
- `resumen_financiero()`: el dashboard en texto compacto.
- Errores de validación o de la API → texto que el agente entiende ("Fecha
  inválida: usa AAAA-MM-DD"), no excepciones. `SessionExpired` sí se propaga
  para que `main.py` la muestre.

### Crew (`crew.py`)
Basado en `01_tasks_simple.py` + `04_tools.py` + `05_tools_v2.py`:
```python
analista = Agent(role="Analista de datos financieros", tools=make_tools(client),
                 allow_delegation=False, llm=llm, ...)
asesor = Agent(role="Asesor de finanzas personales", tools=[],
               allow_delegation=False, llm=llm, ...)
reunir = Task(description="... {pregunta} ... Hoy es {hoy} ... si no es de finanzas
              personales, no uses herramientas y responde FUERA_DE_TEMA",
              agent=analista, expected_output="Cifras exactas con su concepto ...")
responder = Task(description="... responde {pregunta} con esas cifras, en COP ...",
                 agent=asesor, context=[reunir], output_pydantic=RespuestaFinanciera)
Crew(agents=[analista, asesor], tasks=[reunir, responder],
     process=Process.sequential, verbose=<según --verbose>)
```
- `{hoy}` se pasa en `kickoff(inputs=...)` para que "este mes" o "noviembre"
  se conviertan en fechas correctas.
- `LLM(model=config.model, api_key=config.gemini_api_key)`.

### Consola (`main.py`)
```
python main.py "¿Cuánto gasté este mes?"      # una pregunta
python main.py                                 # modo conversación (Enter vacío para salir)
python main.py --verbose "..."                 # muestra el razonamiento de los agentes
```
Pide correo y contraseña de FinTrack (`getpass`, no se ven ni se guardan),
inicia sesión y responde. Imprime la respuesta y, debajo, las cifras usadas.

### Cambios durante la implementación
- CrewAI convierte en texto las excepciones de las herramientas, así que una
  sesión vencida no llegaría a `main.py`. Las herramientas la anotan en
  `ToolState.session_expired` y `main.py` la revisa tras cada respuesta.
- `main.py` desactiva la telemetría anónima de CrewAI
  (`CREWAI_DISABLE_TELEMETRY`, `OTEL_SDK_DISABLED`).
- Los avisos de funciones obsoletas internos de CrewAI se filtran en
  `pytest.ini`.

## Pruebas
Unitarias (`pytest`, sin red ni IA):
- `test_money.py`: suma con `Decimal` sin errores de redondeo; formato
  `$ 1.234.567,50`.
- `test_api_client.py` (servidor HTTP local de prueba de la biblioteca
  estándar): envía `Bearer <token>`; arma bien la query (`type`, `from`, `to`);
  401 → `SessionExpired`; servidor caído → `FinTrackUnavailable`; `repr` no
  muestra el token.
- `test_tools.py` (cliente falso): `balance_periodo` suma y agrupa bien;
  `listar_movimientos` limita a 50 y rechaza tipo o fecha inválidos con un
  mensaje; ninguna herramienta usa métodos distintos de los de lectura.
- `test_crew.py`: `build_crew` crea 2 agentes y 2 tasks en orden secuencial;
  todos con `allow_delegation=False`; las herramientas solo en el analista; la
  última task tiene `output_pydantic=RespuestaFinanciera`; la descripción
  incluye la regla de "solo finanzas personales". (Se construye con un LLM
  falso; no se ejecuta `kickoff`.)
- `test_schemas.py`: `RespuestaFinanciera` valida y rechaza datos mal formados.

Manual (con backend local, usuario de prueba y `GEMINI_API_KEY` real):
- Criterios de aceptación 1 a 4 de `spec.md`.
- `git status` y búsqueda de claves: nada sensible en el repositorio.

## Riesgos
- **Costo y lentitud:** 2 agentes = varias llamadas a la IA por pregunta
  (más que el asistente actual). Se limita con `max_iter` bajo en los agentes.
- **Versiones:** CrewAI cambia rápido; se fijan las versiones en
  `requirements.txt` al instalar.
- **Respuestas inventadas:** se mitiga exigiendo `cifras` en la salida y
  pidiendo al analista que solo use valores de las herramientas.
- **Privacidad:** las cifras salen hacia el proveedor de IA (igual que hoy).
