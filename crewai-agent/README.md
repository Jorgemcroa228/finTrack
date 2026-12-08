# Asistente de finanzas personales con CrewAI (spec 010)

Agente de consola que responde **solo preguntas sobre tus finanzas personales**
en FinTrack (ingresos, gastos, categorías, balance), con tus datos reales.
Es un módulo aparte: no cambia el backend, el frontend ni el asistente web.

## Cómo funciona
Un *Crew* secuencial de dos agentes (como `01_tasks_simple.py` del taller):

1. **Analista de datos financieros**: usa tres herramientas de solo lectura
   sobre la API de FinTrack, con tu sesión:
   - `resumen_financiero`: todo el historial (dashboard).
   - `listar_movimientos(tipo, desde, hasta)`: ingresos o gastos de un período.
   - `balance_periodo(desde, hasta)`: totales y gastos por categoría.
2. **Asesor de finanzas personales**: redacta la respuesta en español y en
   pesos colombianos, con salida estructurada (`RespuestaFinanciera`, como
   `05_tools_v2.py`).

Si preguntas algo que no es de tus finanzas, responde que solo trata ese tema.
El agente no puede crear, editar ni borrar datos, y nunca toca la base de
datos: todo pasa por la API con tu token, así que solo ve tus datos.

## Instalación (una vez)
```powershell
cd crewai-agent
python -m venv .venv
.\.venv\Scripts\python -m pip install -r requirements.txt
copy .env.example .env
```
Abre `crewai-agent/.env` y pon tu clave de Gemini en `GEMINI_API_KEY=`.
Ese archivo está en `.gitignore`: no se sube a git. No pegues la clave en el
chat ni en el código.

| Variable | Para qué | Por defecto |
|----------|----------|-------------|
| `GEMINI_API_KEY` | Clave de Gemini (https://aistudio.google.com/apikey) | — (obligatoria) |
| `MODEL` | Modelo de IA | `gemini/gemini-2.5-flash` |
| `FINTRACK_API_URL` | API de FinTrack | `http://localhost:3000/api` |

## Uso
Con el backend encendido (`cd backend && ./mvnw spring-boot:run`):
```powershell
cd crewai-agent
.\.venv\Scripts\python main.py "¿Cuál es mi balance de este mes?"
.\.venv\Scripts\python main.py              # conversación; línea vacía para salir
.\.venv\Scripts\python main.py --verbose "¿En qué gasto más?"   # ver el razonamiento
```
Te pide el correo y la contraseña de FinTrack (la contraseña no se ve ni se
guarda). Ejemplos de preguntas:
- ¿Cuánto gasté en Alimentación en noviembre?
- ¿Cuál es mi balance de este año?
- ¿En qué categoría gasto más? ¿Cómo podría ahorrar?

## Pruebas
```powershell
cd crewai-agent
.\.venv\Scripts\python -m pytest
```
No llaman a la IA ni al backend reales (usan datos falsos y un servidor local).

## Privacidad
- Tus cifras se envían a Google (Gemini) para redactar la respuesta, igual
  que con el asistente web.
- La telemetría anónima de CrewAI está desactivada en `main.py`.
- El token de sesión solo vive en memoria y nunca se imprime.
