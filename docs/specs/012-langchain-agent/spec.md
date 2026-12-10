# 012 - LangChain Agent (agente de finanzas con LangChain, FastAPI y Gemini)

Plan: `plan.md`. Tasks: `tasks.md`.

> **Estado: aprobada (2026-12-09).** Ver Decisiones.

## Objetivo
Reemplazar el agente de CrewAI (spec 010), que da muchos errores, por un agente
hecho con **LangChain** y el LLM **Gemini**, expuesto como un servicio HTTP con
**FastAPI**. Hace lo mismo que el de la spec 010: responde **solo preguntas
sobre las finanzas personales del usuario** con sus datos reales de FinTrack.

## Alcance
| Incluye | No incluye |
|---------|------------|
| Carpeta nueva `ai-agent/` con el agente en LangChain | Crear, editar o borrar movimientos |
| Servicio FastAPI con `POST /chat` (puerto 8000) | Leer la base de datos directamente |
| Las mismas 3 herramientas de solo lectura de la spec 010 | Historial de conversación entre peticiones (cada pregunta es independiente) |
| Respuesta estructurada (Pydantic), la misma de la spec 010 | Desplegarlo en la nube |
| Borrar `crewai-agent/` cuando el nuevo agente pase sus pruebas | Cambiar el backend o el frontend (ver Preguntas abiertas, 2) |
| Pruebas unitarias con `pytest`, sin llamar a la IA ni al backend reales | |

## Historias
- Como usuario de FinTrack, quiero preguntar "¿cuánto gasté este mes en
  Alimentación?" y recibir una respuesta clara con mis cifras reales.
- Como usuario, si pregunto algo que no es de mis finanzas, quiero que el
  agente me diga amablemente que solo responde sobre mis finanzas.
- Como desarrollador, quiero llamar al agente por HTTP para poder conectarlo
  después con la web.

## Reglas
### Agente (LangChain)
- **Un solo agente con herramientas** (tool calling de Gemini). En CrewAI
  había dos agentes (analista y asesor); en LangChain un agente con buenas
  instrucciones hace las dos cosas con menos llamadas a la IA y menos errores.
- Instrucciones del agente: usar las herramientas para obtener cifras exactas,
  nunca inventar números, responder en español, breve, en pesos colombianos
  (`$ 1.234.567,50`). Puede dar consejos generales de ahorro o presupuesto,
  pero no recomienda productos financieros concretos.
- La respuesta final sale con **salida estructurada** (`RespuestaFinanciera`).
- Modelo: `gemini-2.5-flash` por defecto, configurable con la variable `MODEL`.

### Herramientas (solo lectura, sobre la API de FinTrack)
Las mismas de la spec 010, con `@tool` de LangChain:

| Herramienta | Qué devuelve | Endpoint |
|-------------|--------------|----------|
| `resumen_financiero` | Ingresos, gastos, balance, últimos movimientos y gastos por categoría | `GET /api/dashboard` |
| `listar_movimientos(tipo, desde, hasta)` | Ingresos o gastos de un período (máx. 50) | `GET /api/transactions?type=&from=&to=` |
| `balance_periodo(desde, hasta)` | Totales y gastos por categoría de un período | `GET /api/transactions` (dos llamadas) |

- Llaman a la API **con el token del usuario** (JWT), así el backend aplica sus
  reglas: cada usuario solo ve sus datos.
- Solo `GET`. El dinero se maneja con `Decimal`, no con `float`.
- Se reutiliza la lógica que ya funciona de `crewai-agent/` (`api_client`,
  `money`, `schemas`), sin CrewAI.

### API (FastAPI)
```
POST /chat
  Header: Authorization: Bearer <JWT de FinTrack>
  Body:   { "pregunta": "¿Cuál es mi balance de este mes?" }
  200 →   RespuestaFinanciera
  400 →   pregunta vacía o de más de 500 caracteres
  401 →   falta el token, o FinTrack lo rechaza (inválido o vencido)
  502 →   Gemini o el backend de FinTrack no responden
GET /health → { "status": "ok" }
```
- El servicio **no guarda** el token: lo usa solo durante la petición.
- CORS solo para `http://localhost:4200` (configurable con `CORS_ALLOWED_ORIGIN`).
- Los errores no muestran detalles técnicos ni el token.

### Solo finanzas personales
Si la pregunta no trata de las finanzas del usuario, el agente no usa
herramientas y responde "Solo puedo responder preguntas sobre tus finanzas
personales en FinTrack." con `fuera_de_tema = true`.

### Respuesta (Pydantic, igual que la spec 010)
```
RespuestaFinanciera
  respuesta: str
  cifras: list[Cifra]        # Cifra { concepto: str, valor: Decimal }
  herramientas_usadas: list[str]
  fuera_de_tema: bool
```

### Seguridad
- `GEMINI_API_KEY` solo en variables de entorno o en `ai-agent/.env`, que git
  ignora. Nunca en el código, en el chat ni en los logs.
- Las cifras del usuario se envían a Google (Gemini) para redactar la
  respuesta, igual que con el asistente actual.

## Dependencias nuevas (requieren aprobación, AGENTS.md)
| Paquete | Para qué |
|---------|----------|
| `langchain` | Agente con herramientas y salida estructurada |
| `langchain-google-genai` | Conector oficial de LangChain para Gemini |
| `fastapi` | API HTTP |
| `uvicorn` | Servidor para correr FastAPI |
| `python-dotenv` | Leer `.env` (ya se usaba) |
| `pytest` | Pruebas (ya se usaba) |
| `httpx` | Solo pruebas: lo necesita el `TestClient` de FastAPI |

Se quitan `crewai` y `google-genai` al borrar `crewai-agent/`.

## Criterios de aceptación
1. `POST /chat` con "¿Cuál es mi balance de este mes?" y un token válido
   responde con el balance correcto del dueño del token.
2. "¿Cuánto gasté en Alimentación en noviembre?" usa `balance_periodo` o
   `listar_movimientos` y da la cifra correcta.
3. "¿Qué tiempo hace hoy?" responde `fuera_de_tema = true` y no llama a la API
   de FinTrack.
4. Sin token, o con uno inválido o vencido, responde 401 con un mensaje claro.
5. Ningún archivo del repositorio contiene claves ni tokens.
6. `pytest` en verde, sin llamar a Gemini ni al backend reales.
7. `crewai-agent/` se borra y AGENTS.md se actualiza con los comandos nuevos.

## Decisiones (2026-12-09)
El usuario pidió rehacer el agente con LangChain, FastAPI y Gemini porque el
de CrewAI daba muchos errores, y respondió las preguntas abiertas:
1. **Carpeta:** `ai-agent/` nueva; `crewai-agent/` se borra cuando el nuevo
   agente pase sus pruebas.
2. **Web:** esta spec solo crea el servicio; conectar la web queda para otra
   spec.
3. **Dependencias:** aprobadas las de la tabla, con versiones fijas en
   `requirements.txt`.
