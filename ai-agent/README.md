# Asistente de finanzas personales con LangChain + Gemini (spec 012)

Servicio HTTP (FastAPI) con un agente de LangChain que responde **solo
preguntas sobre tus finanzas personales** en FinTrack, con tus datos reales.
Reemplaza al agente de CrewAI de la spec 010.

## Cómo funciona
Un agente de LangChain (`create_agent`) con Gemini (`gemini-2.5-flash`) y tres
herramientas de solo lectura sobre la API de FinTrack:
- `resumen_financiero`: todo el historial (dashboard).
- `listar_movimientos(tipo, desde, hasta)`: ingresos o gastos de un período.
- `balance_periodo(desde, hasta)`: totales y gastos por categoría.

La respuesta siempre tiene la forma `RespuestaFinanciera` (salida
estructurada). El agente no puede crear, editar ni borrar datos y nunca toca
la base de datos: todo pasa por la API con **tu token**, así que solo ve tus
datos. El servicio no guarda el token.

## Instalación (una vez)
```powershell
cd ai-agent
python -m venv .venv
.\.venv\Scripts\python -m pip install -r requirements.txt
copy .env.example .env
```
Pon tu clave de Gemini en `ai-agent/.env` (`GEMINI_API_KEY=`). Ese archivo
está en `.gitignore`. **Nunca** pongas la clave en `.env.example`.

| Variable | Para qué | Por defecto |
|----------|----------|-------------|
| `GEMINI_API_KEY` | Clave de Gemini (https://aistudio.google.com/apikey) | — (obligatoria) |
| `MODEL` | Modelo de Gemini | `gemini-2.5-flash` |
| `FINTRACK_API_URL` | API de FinTrack | `http://localhost:3000/api` |
| `CORS_ALLOWED_ORIGIN` | Origen web permitido | `http://localhost:4200` |

## Uso
Con el backend encendido (`cd backend && ./mvnw spring-boot:run`):
```powershell
cd ai-agent
.\.venv\Scripts\python -m uvicorn app.main:create_app --factory --port 8000
```
Documentación interactiva: http://localhost:8000/docs

```
POST /chat
Authorization: Bearer <tu JWT de FinTrack>
{ "pregunta": "¿Cuál es mi balance de este mes?" }
```
| Código | Cuándo |
|--------|--------|
| 200 | Respuesta (`respuesta`, `cifras`, `herramientas_usadas`, `fuera_de_tema`) |
| 400 | Pregunta vacía o de más de 500 caracteres |
| 401 | Sin token, o token inválido o vencido |
| 502 | Gemini o el backend de FinTrack no responden |

`GET /health` → `{"status": "ok"}`.

## Pruebas
```powershell
cd ai-agent
.\.venv\Scripts\python -m pytest
```
No llaman a Gemini ni al backend reales (modelo falso y servidor local).

## Privacidad
Tus cifras se envían a Google (Gemini) para redactar la respuesta, igual que
con el asistente web.
