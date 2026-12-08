# FinTrack - Worker de correos

Servicio serverless en **Cloudflare Workers** (TypeScript) que envía los
correos de FinTrack con la API de **Resend**. Solo lo llama el backend
(spec 005, módulo M5).

## Qué hace
`POST /notify` con `Authorization: Bearer <WORKER_SECRET>` y uno de estos cuerpos
(son exactamente los que envía `NotificationClient` del backend):

```json
{ "type": "WELCOME", "to": "ana@mail.com", "name": "Ana" }
```
```json
{ "type": "NEW_EXPENSE", "to": "ana@mail.com", "name": "Ana",
  "expense": { "description": "Mercado", "amount": "120.50", "category": "Alimentación", "date": "2026-12-01" } }
```

| Respuesta | Cuándo |
|-----------|--------|
| 202 | Resend aceptó el correo |
| 400 | Cuerpo inválido (correo, nombre, valor, fecha…) |
| 401 | Falta el secreto o no coincide |
| 404 / 405 | Otra ruta / otro método |
| 413 | Cuerpo de más de 8 KB |
| 500 | Faltan `RESEND_API_KEY`, `WORKER_SECRET` o `EMAIL_FROM` |
| 502 | Resend rechazó el correo o no respondió |

Seguridad:
- El secreto se compara sin revelar por tiempos cuánto coincide.
- Todos los datos se escapan antes de ir al HTML, y el asunto no admite saltos de línea.
- El log no incluye direcciones de correo.

## Configuración
| Nombre | Tipo | Dónde | Descripción |
|--------|------|-------|-------------|
| `RESEND_API_KEY` | secreto | `wrangler secret put` | API key de Resend |
| `WORKER_SECRET` | secreto | `wrangler secret put` | El mismo valor que `WORKER_SECRET` del backend |
| `EMAIL_FROM` | variable | `wrangler.toml` | Remitente. Por defecto `FinTrack <onboarding@resend.dev>` |

Sin un dominio verificado en Resend, el remitente de prueba
`onboarding@resend.dev` **solo entrega al correo del dueño de la cuenta de
Resend**. Para enviar a cualquier usuario, verifica un dominio en Resend y cambia
`EMAIL_FROM` (por ejemplo `FinTrack <no-reply@tu-dominio.com>`).

## Comandos
```powershell
cd cloudflare-worker
npm install
npm test            # pruebas unitarias (Vitest, sin red)
npm run typecheck   # TypeScript
```

### Probar en local
1. Copia `.dev.vars.example` a `.dev.vars` (no se sube a git) y pon tu clave de
   Resend y un secreto.
2. `npm run dev` → `http://127.0.0.1:8787`.
3. Arranca el backend con el mismo secreto:
   ```powershell
   $env:WORKER_URL = "http://127.0.0.1:8787"
   $env:WORKER_SECRET = "el-mismo-secreto-de-.dev.vars"
   .\mvnw.cmd spring-boot:run
   ```
4. Regístrate o crea un gasto: el correo llega al buzón (o se ve el motivo del
   fallo en la terminal de `npm run dev`).

### Desplegar (Wrangler CLI)
```powershell
npx wrangler login                      # abre el navegador, una sola vez
npx wrangler secret put RESEND_API_KEY  # pega la clave cuando la pida
npx wrangler secret put WORKER_SECRET
npm run deploy                          # imprime la URL *.workers.dev
```
Después, en el backend desplegado: `WORKER_URL=https://fintrack-notifications.<tu-subdominio>.workers.dev`
y el mismo `WORKER_SECRET`.

## Estructura
| Archivo | Qué hace |
|---------|----------|
| `src/index.ts` | Punto de entrada. Solo exporta el *handler* por defecto: el runtime rechaza cualquier otra exportación |
| `src/handler.ts` | Ruta `/notify`: secreto, límites, validación, envío y códigos de respuesta |
| `src/validate.ts` | Valida el cuerpo que manda el backend |
| `src/email.ts` | Plantillas HTML y texto, formato de dinero y fecha, escape de HTML |
| `src/resend.ts` | Llamada a la API de Resend con `fetch` |
| `test/worker.test.ts` | Pruebas unitarias |
