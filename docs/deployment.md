# Despliegue de FinTrack

Guía para publicar FinTrack con la línea de comandos (spec 005, M7).
**Estado (2026-12-09):** **desplegado en Azure** (sección "Despliegue real en
Azure"). Las secciones de Railway / Vercel / Cloudflare quedan como alternativa;
el Worker de correos todavía no está desplegado.

## Piezas
| Pieza | Dónde | Cómo se publica |
|-------|-------|-----------------|
| Base de datos MySQL | Railway (servicio MySQL) | `railway add --database mysql` |
| Backend Spring Boot (`backend/`) | Railway (con `backend/Dockerfile`) | `railway up` |
| Worker de correos (`cloudflare-worker/`) | Cloudflare Workers | `npm run deploy` (wrangler) |
| Frontend Angular (`frontend/`) | Vercel (con `frontend/vercel.json`) | `vercel --prod` |

El agente IA (`ai-agent/`, spec 012, LangChain + FastAPI) por ahora solo corre en local y no se despliega.

## Reglas de seguridad
- Las claves (`JWT_SECRET`, `GEMINI_API_KEY`, `RESEND_API_KEY`,
  `WORKER_SECRET`, contraseñas) **solo** se escriben en los paneles o con los
  comandos de cada plataforma. Nunca en el código, en git ni en el chat.
- Cada `login` (`railway login`, `vercel login`, `npx wrangler login`) lo hace
  el dueño de la cuenta en su propia terminal.
- `WORKER_SECRET` debe ser **el mismo** en Railway (backend) y en Cloudflare
  (Worker). Para generar uno:
  `node -e "console.log(require('crypto').randomBytes(32).toString('hex'))"`.
- Antes de cada despliegue: `./mvnw test`, `ng test`, `npm test` (Worker) en
  verde.

## Requisitos
- Cuentas en Railway, Vercel, Cloudflare y Resend.
- CLIs: `npm i -g @railway/cli vercel` (wrangler ya está en
  `cloudflare-worker/` y se usa con `npx`).

## 1. Worker de correos (Cloudflare)
```powershell
cd cloudflare-worker
npx wrangler login                          # abre el navegador
npx wrangler secret put RESEND_API_KEY      # pega la clave de Resend
npx wrangler secret put WORKER_SECRET       # pega el secreto compartido
npm test
npm run deploy                              # imprime https://fintrack-notifications.<cuenta>.workers.dev
```
Sin dominio verificado en Resend, los correos solo llegan al email de la cuenta
de Resend (`EMAIL_FROM` en `wrangler.toml`).

## 2. Base de datos y backend (Railway)
```powershell
cd backend
railway login
railway init                                # proyecto nuevo, p. ej. "fintrack"
railway add --database mysql                # servicio MySQL
railway add --service backend               # servicio del backend
railway link                                # elige el servicio "backend"
```
Variables del servicio **backend** (`railway variables --set "CLAVE=valor"` o
en el panel). Las de la base usan las referencias de Railway al servicio MySQL:

| Variable | Valor |
|----------|-------|
| `DB_URL` | `jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}` |
| `DB_USER` | `${{MySQL.MYSQLUSER}}` |
| `DB_PASSWORD` | `${{MySQL.MYSQLPASSWORD}}` |
| `JWT_SECRET` | aleatorio, mínimo 32 caracteres |
| `CORS_ALLOWED_ORIGIN` | URL de Vercel (paso 3), p. ej. `https://fintrack.vercel.app` |
| `WORKER_URL` | URL del Worker (paso 1) |
| `WORKER_SECRET` | el mismo del Worker |
| `GEMINI_API_KEY` | clave de Gemini (asistente) |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | opcionales: crean el primer administrador |

`PORT` lo pone Railway. Las migraciones Flyway (V1–V6) se aplican solas al
arrancar.
```powershell
railway up                                  # construye con backend/Dockerfile
railway domain                              # genera https://<backend>.up.railway.app
```

## 3. Frontend (Vercel)
```powershell
cd frontend
vercel login
vercel link                                 # proyecto nuevo, carpeta frontend
vercel env add API_URL production           # https://<backend>.up.railway.app/api
vercel --prod
```
`vercel.json` compila con `npm run build:prod`, que escribe `API_URL` en
`environment.production.ts` (debe ser `https://…/api`), y redirige todas las
rutas a `index.html` para que `/login`, `/wallets`, etc. funcionen al recargar.

Después, en Railway: `CORS_ALLOWED_ORIGIN` = la URL de Vercel, y redesplegar
el backend (`railway up`).

## 4. Verificación en producción
1. Abrir la URL de Vercel: página principal con el cielo y la billetera.
2. Registrarse → llega el correo de bienvenida.
3. Crear una billetera, agregar dinero y un gasto → saldo e historial
   correctos; llega el correo de nuevo gasto.
4. Dashboard con los totales; Ingresos / Gastos con la etiqueta de billetera.
5. Asistente: "¿Cuál es mi balance?" responde con las cifras.
6. Con otro usuario, nada de lo anterior es visible.
7. Recargar `/wallets` directamente: carga (no 404).

## Despliegue real en Azure (2026-12-09)
Suscripción "Azure for Students". Solo permite las regiones brazilsouth,
chilecentral, canadacentral, francecentral y spaincentral; MySQL Flexible
solo está disponible en chilecentral y spaincentral, y Static Web Apps en
ninguna. Por eso todo va en **Chile Central** y el frontend usa el sitio web
estático de Azure Storage.

| Pieza | Recurso | URL |
|-------|---------|-----|
| Frontend | Storage `fintrackwebc15584` (sitio estático, `$web`) | https://fintrackwebc15584.z47.web.core.windows.net |
| Backend | App Service `fintrack-api-c15584` (plan `fintrack-plan`, B1 Linux, Java 17) | https://fintrack-api-c15584.azurewebsites.net/api |
| Base de datos | MySQL Flexible `fintrack-db-c15584` (B1ms, 8.0, BD `fintrack`) | privada (solo servicios de Azure) |
| Worker de correos | — | pendiente (`npx wrangler login`) |

Todo está en el grupo de recursos `fintrack-rg`. Para borrarlo todo:
`az group delete -n fintrack-rg`.

### Variables del backend (App Service → Configuración)
`DB_URL` (`jdbc:mysql://fintrack-db-c15584.mysql.database.azure.com:3306/fintrack?sslMode=REQUIRED`),
`DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `CORS_ALLOWED_ORIGIN` (URL del
frontend), `PORT=80`, `SERVER_PORT=80`. La contraseña de la base y el
`JWT_SECRET` se generaron al azar y solo están en Azure.

Faltan, para activar funciones:
```powershell
az webapp config appsettings set -g fintrack-rg -n fintrack-api-c15584 --settings GEMINI_API_KEY=TU_CLAVE
# Cuando el Worker esté desplegado:
az webapp config appsettings set -g fintrack-rg -n fintrack-api-c15584 --settings WORKER_URL=https://... WORKER_SECRET=EL_MISMO_DEL_WORKER
```

### Volver a desplegar
```powershell
# Backend
cd backend; ./mvnw package -DskipTests
az webapp deploy -g fintrack-rg -n fintrack-api-c15584 --src-path target/backend-0.0.1-SNAPSHOT.jar --type jar
# Frontend (luego: git checkout -- src/environments/environment.production.ts)
cd frontend; $env:API_URL="https://fintrack-api-c15584.azurewebsites.net/api"; npm run build:prod
az storage blob upload-batch --account-name fintrackwebc15584 --auth-mode key -d '$web' -s dist/frontend/browser --overwrite
```

### Notas
- El sitio estático usa `index.html` también como página de error: las rutas
  como `/wallets` cargan la aplicación aunque el código HTTP sea 404.
- El cortafuegos de MySQL permite "todos los servicios de Azure" (regla
  `azure-access`); la base exige TLS y contraseña.
- Verificado en producción (2026-12-09): API de punta a punta 24/24 y
  navegador 33/33 sobre las URLs de arriba, con usuarios temporales borrados
  al terminar.

## Verificado en local (2026-12-08)
- `npm run build:prod` (frontend) y `./mvnw package` (backend) sin errores.
- Backend nuevo contra MySQL local: migración V6 aplicada; prueba de extremo a
  extremo de la API (24/24) y del navegador (33/33); el Worker envió los 4
  correos de prueba a direcciones de prueba de Resend (202).
