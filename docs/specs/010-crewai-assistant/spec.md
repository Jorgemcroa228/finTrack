# 010 - CrewAI Assistant (agente de finanzas personales con CrewAI)

Plan: `plan.md`. Tasks: `tasks.md`.

## Objetivo
Adaptar la plantilla de CrewAI del taller (`intro.py`, `01_tasks_simple.py`,
`04_tools.py`, `05_tools_v2.py`…) a FinTrack: un agente que **solo responde
preguntas sobre las finanzas personales del usuario**, con sus datos reales
de FinTrack (ingresos, gastos, categorías y balance).

Es un **módulo nuevo en Python** (`crewai-agent/`), aparte del backend en Java.
No cambia el backend, el frontend ni el asistente actual con Gemini
(spec 005), que sigue funcionando igual.

## Alcance
| Incluye | No incluye |
|---------|------------|
| Carpeta `crewai-agent/` con un Crew de 2 agentes | Cambiar el backend, el frontend o el asistente de la spec 005 |
| 3 herramientas de solo lectura sobre la API de FinTrack | Crear, editar o borrar movimientos |
| Respuesta estructurada (Pydantic) | Leer la base de datos directamente |
| Ejecución por consola: `python main.py "pregunta"` | Exponerlo por HTTP o en la web (ver Preguntas abiertas, 1) |
| Pruebas unitarias con `pytest`, sin llamar a la IA | Desplegarlo en la nube |

## Historias
- Como usuario de FinTrack, quiero preguntar "¿cuánto gasté este mes en
  Alimentación?" o "¿cuál es mi balance de noviembre?" y recibir una respuesta
  clara con mis cifras reales.
- Como usuario, si pregunto algo que no es de mis finanzas personales (el
  clima, programación, noticias), quiero que el agente me diga amablemente que
  solo responde sobre mis finanzas.

## Reglas
### Qué toma de la plantilla
- **Proceso secuencial** (`01_tasks_simple.py`): dos Tasks en orden; la
  segunda recibe el resultado de la primera.
- **Herramientas** (`04_tools.py`): funciones Python con `@tool` que el
  agente decide usar.
- **Salida estructurada** (`05_tools_v2.py`): `output_pydantic` para que la
  respuesta tenga siempre la misma forma.
- **Sin supervisor jerárquico** (`02_tasks_supervisor.py`,
  `supervisor_explicito.py`): para preguntas y respuestas cortas, el gerente
  solo suma llamadas a la IA, costo y riesgo de bucles. Todos los agentes con
  `allow_delegation=False`.
- **Sin Tasks asíncronas** (`03_tasks_async.py`): una pregunta no tiene
  partes independientes que valga la pena paralelizar.

### Agentes
1. **Analista de datos financieros:** consulta las herramientas y reúne las
   cifras exactas que pide la pregunta. Nunca inventa números.
2. **Asesor de finanzas personales:** con esas cifras, redacta la respuesta en
   español, clara y breve, en pesos colombianos (`$ 1.234.567,50`). Puede dar
   consejos generales de ahorro o presupuesto basados en los datos, pero no
   recomienda productos financieros concretos (acciones, criptomonedas,
   bancos).

### Herramientas (solo lectura, sobre la API de FinTrack)
| Herramienta | Qué devuelve | Endpoint |
|-------------|--------------|----------|
| `resumen_financiero` | Total de ingresos, total de gastos, balance, últimos movimientos y gastos por categoría (todo el historial) | `GET /api/dashboard` |
| `listar_movimientos(tipo, desde, hasta)` | Ingresos o gastos de un período (máx. 50, los más recientes) | `GET /api/transactions?type=&from=&to=` |
| `balance_periodo(desde, hasta)` | Ingresos, gastos y balance de un período, más gastos por categoría | `GET /api/transactions` (dos llamadas) y suma en Python |

- Las herramientas llaman a la API **con el token del usuario** (JWT). Así el
  backend aplica sus reglas: cada usuario solo ve sus datos. El agente nunca
  se conecta a la base de datos.
- Solo usan `GET`. No hay herramientas para crear, editar ni borrar.
- El dinero se maneja con `Decimal`, no con `float`.

### Solo finanzas personales
- Si la pregunta no trata de las finanzas personales del usuario, el agente
  no usa herramientas y responde: "Solo puedo responder preguntas sobre tus
  finanzas personales en FinTrack." (`fuera_de_tema = true`).

### Respuesta (Pydantic)
```
RespuestaFinanciera
  respuesta: str            # texto para el usuario, en español
  cifras: list[Cifra]       # cifras usadas, para poder verificarlas
  herramientas_usadas: list[str]
  fuera_de_tema: bool
Cifra
  concepto: str             # p. ej. "Gastos en Alimentación, nov. 2026"
  valor: Decimal
```

### Modelo de IA
- Por defecto **Gemini** (`gemini/gemini-2.5-flash`), con la misma
  `GEMINI_API_KEY` que ya usa el asistente. La plantilla usa OpenAI
  (`gpt-4o-mini`); se puede cambiar con la variable `MODEL` sin tocar el
  código (ver Preguntas abiertas, 2).

### Seguridad
- Claves (`GEMINI_API_KEY`) y token de FinTrack (`FINTRACK_TOKEN`) solo en
  variables de entorno o en `crewai-agent/.env`, que git ignora. Nunca en el
  código, en el chat ni en los logs.
- La salida de consola (`verbose`) no muestra el token.
- Igual que el asistente actual, las cifras del usuario se envían al
  proveedor de IA (Google) para que redacte la respuesta.

## Criterios de aceptación
1. `python main.py "¿Cuál es mi balance de este mes?"` responde con el balance
   correcto del usuario dueño del token.
2. "¿Cuánto gasté en Alimentación en noviembre?" usa `balance_periodo` o
   `listar_movimientos` y da la cifra correcta.
3. "¿Qué tiempo hace hoy?" responde que solo trata finanzas personales y no
   llama a la API.
4. Con un token inválido o vencido, el agente dice que hay que iniciar sesión
   de nuevo; no muestra un error técnico.
5. Ningún archivo del repositorio contiene claves ni tokens.
6. `pytest` en verde, sin llamar a la IA ni al backend reales.

## Decisiones (2026-12-08)
El usuario aprobó la spec con "crealo", sin responder las preguntas: se usan
las opciones por defecto (solo consola, Gemini, login con correo y contraseña
en la consola) y las dependencias listadas. Para usar Gemini, `crewai` 1.x
necesita su extra oficial `crewai[google-genai]`, que añade el paquete
`google-genai`; se instaló como parte de la dependencia aprobada.

## Preguntas abiertas (respuestas por defecto aplicadas)
1. **Integración:** *por defecto*, solo por consola (como la plantilla). ¿Lo
   quieres además en la web? Opciones: (a) el backend lo usa en lugar de la
   llamada directa a Gemini, (b) conviven y se elige con una variable. Las dos
   necesitan exponerlo por HTTP (FastAPI, otra dependencia) y desplegarlo.
2. **Modelo:** *por defecto*, Gemini con tu clave actual. ¿O prefieres
   OpenAI (`gpt-4o-mini`), como la plantilla? Necesitaría una
   `OPENAI_API_KEY`.
3. **Dependencias nuevas (AGENTS.md pide aprobarlas):** `crewai`,
   `python-dotenv` y `pytest` (solo para pruebas). `pydantic` viene con
   `crewai`. No hace falta `crewai-tools`. ¿Las apruebas?
4. **Cómo obtiene el token:** *por defecto*, el usuario inicia sesión en la web
   y copia su token, o el script pide correo y contraseña y llama a
   `POST /api/auth/login`. ¿Cuál prefieres? (Por defecto: pedir correo y
   contraseña en la consola, sin guardarlos.)
