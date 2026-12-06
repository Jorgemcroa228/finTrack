# finTrack - Backend

API REST en Java (Spring Boot) en `http://localhost:3000/api`.

## Base de datos (una sola vez)
Con MySQL 8 arrancado, entra como administrador (`mysql -u root -p`) y ejecuta,
cambiando la contraseña:

```sql
CREATE DATABASE fintrack CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'fintrack_app'@'localhost' IDENTIFIED BY 'cambia-esta-clave';
GRANT ALL PRIVILEGES ON fintrack.* TO 'fintrack_app'@'localhost';
FLUSH PRIVILEGES;
```

El esquema (tablas) lo crea Flyway al arrancar, con los archivos de
`src/main/resources/db/migration`. No se borra al reiniciar.

## Variables de entorno
| Variable | Por defecto | Descripción |
|----------|-------------|-------------|
| `DB_URL` | `jdbc:mysql://localhost:3306/fintrack` | URL JDBC de MySQL |
| `DB_USER` | `fintrack_app` | Usuario de la base |
| `DB_PASSWORD` | (vacío) | Contraseña del usuario |
| `JWT_SECRET` | (aleatorio) | Secreto para firmar los JWT, **mínimo 32 caracteres**. Si no se define se usa uno aleatorio y las sesiones se pierden al reiniciar el backend. |
| `JWT_EXPIRATION_MINUTES` | `60` | Minutos que dura una sesión |
| `ADMIN_EMAIL` | (vacío) | Correo del primer administrador |
| `ADMIN_PASSWORD` | (vacío) | Contraseña del primer administrador (mínimo 8 caracteres) |
| `PORT` | `3000` | Puerto HTTP (Railway lo asigna en producción) |
| `CORS_ALLOWED_ORIGIN` | `http://localhost:4200` | Origen del frontend permitido por CORS |
| `WORKER_URL` | (vacío) | URL del Cloudflare Worker de correos. Vacío = los correos solo se escriben en el log |
| `WORKER_SECRET` | (vacío) | Secreto compartido con el Worker (cabecera `Authorization: Bearer`) |
| `GEMINI_API_KEY` | (vacío) | Clave de Gemini (Google AI Studio). Sin ella el asistente responde 503 |
| `GEMINI_MODEL` | `gemini-2.5-flash` | Modelo de Gemini usado por el asistente |

### Primer administrador
Al arrancar, si **no existe ningún administrador** y están definidas
`ADMIN_EMAIL` y `ADMIN_PASSWORD`, el backend crea ese usuario con rol `ADMIN`
(o promueve al usuario que ya tenga ese correo, sin cambiar su contraseña).
Si ya hay un administrador no hace nada, así que después puedes quitar estas
variables. Los demás administradores se nombran desde la página `/admin/users`.

PowerShell (las variables solo duran en esa terminal):
```powershell
$env:DB_PASSWORD = "cambia-esta-clave"
$env:JWT_SECRET = "una-frase-secreta-larga-de-al-menos-32-caracteres"
$env:ADMIN_EMAIL = "admin@fintrack.local"     # solo la primera vez
$env:ADMIN_PASSWORD = "clave-del-admin"       # solo la primera vez
```

## Ingresos, gastos, dashboard y asistente (spec 005)
- `GET /api/categories?type=INCOME|EXPENSE`: categorías predeterminadas
  (las crea la migración `V4`).
- `GET|POST /api/transactions`, `PUT|DELETE /api/transactions/{id}`: ingresos y
  gastos del usuario del token (`?type=` obligatorio al listar; `from`/`to` opcionales).
- `GET /api/dashboard`: total de ingresos, total de gastos, balance, 5 últimos
  movimientos y gastos por categoría.
- `POST /api/assistant/chat` `{ message, history }`: asistente con Gemini y las
  herramientas `getBalance` y `getExpensesByCategory`, siempre sobre los datos
  del usuario del token.
- Al registrarse y al crear un gasto se pide un correo al Worker después de
  guardar (en segundo plano); si falla, solo queda en el log.

## Comandos
- Levantar: `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`)
- Pruebas: `./mvnw test` (no necesitan MySQL)
