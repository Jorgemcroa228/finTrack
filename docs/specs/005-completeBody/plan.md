# Plan 005 - Complete Body

Spec: `spec.md`. Tasks: `tasks.md`.

Decisión del usuario: **se mantiene la base MySQL existente** (solo se añaden
tablas con Flyway), Java 17, se reajusta el backend y **no se toca lo ya hecho
en el frontend**: login, navbar, cielo, billeteras, cuenta y admin quedan igual;
solo se añaden rutas y páginas nuevas. Se mantienen ADMIN y billeteras. Si T0 decide otra cosa, se ajusta este
plan antes de programar.

## Vista general
```
┌─────────────┐  REST + JWT   ┌──────────────────────┐  JDBC  ┌────────────┐
│ Angular     │ ────────────▶ │ Spring Boot (Railway)│ ─────▶ │   MySQL    │
│ (Vercel)    │               │ /api                 │        │ (Railway)  │
└─────────────┘               │                      │        └────────────┘
                              │  ├─ Gemini API ◀─────┼── function calling (HTTPS)
                              │  └─ Worker ──────────┼──▶ Cloudflare Worker ──▶ Resend
                              └──────────────────────┘     (POST /notify)
```
- El backend sigue siendo un monolito; el Worker es un proyecto aparte en
  `cloudflare-worker/`.
- Los servicios externos (Gemini, Worker) se llaman con `RestClient` de Spring
  (ya incluido en `spring-boot-starter-webmvc`): no hace falta SDK.

## Dependencias nuevas (requieren tu aprobación)
| Dónde | Dependencia | Para qué | Alternativa sin ella |
|-------|-------------|----------|----------------------|
| ~~backend~~ | ~~`org.postgresql:postgresql`~~ | No hace falta: se mantiene MySQL | — |
| ~~backend~~ | ~~`flyway-database-postgresql`~~ | No hace falta: se mantiene MySQL | — |
| ~~backend (test)~~ | ~~Testcontainers~~ | Descartado: los repositorios se probaron contra MySQL local | — |
| cloudflare-worker | `wrangler` (dev) | Ejecutar y desplegar el Worker | Ninguna (lo exige el enunciado) |
| cloudflare-worker | `typescript` (dev) | Worker en TypeScript | Ninguna (lo exige el enunciado) |
| cloudflare-worker | `vitest` (dev) | Pruebas unitarias del Worker | Ninguna (AGENTS.md exige pruebas) |
| herramientas | Railway CLI, Vercel CLI | Desplegar (M7) | Se instalan globalmente, no en el proyecto |

Se mantienen `mysql-connector-j` y `flyway-mysql`. Resend se llama con `fetch` (sin
SDK). La gráfica del dashboard se hace con HTML/CSS (sin librería de gráficas).

---

## M0 - Base técnica
- Sin cambio de base de datos ni de Java: MySQL y Java 17 como hasta ahora.
  No se agregan dependencias al backend.
- Nuevas propiedades (todas por variable de entorno): `WORKER_URL`,
  `WORKER_SECRET`, `GEMINI_API_KEY`, `GEMINI_MODEL`.
- `app.cors.allowed-origin` pasa a leer `${CORS_ALLOWED_ORIGIN:http://localhost:4200}`
  (para Vercel en producción).
- Docs: `product.md` y `backend/README.md` (variables nuevas).

## M1 - Base de datos
`V4__create_categories.sql`
| Columna | Tipo | Notas |
|---------|------|-------|
| id | BIGINT IDENTITY PK | |
| name | VARCHAR(50) NOT NULL | Único junto con `type` |
| type | VARCHAR(10) NOT NULL | `CHECK (type IN ('INCOME','EXPENSE'))` |

Incluye los `INSERT` de las 10 categorías predeterminadas (spec → Reglas).
Sintaxis MySQL, igual que V2/V3 (`AUTO_INCREMENT`, `DATETIME(6)`).

`V5__create_transactions.sql`
| Columna | Tipo | Notas |
|---------|------|-------|
| id | BIGINT IDENTITY PK | |
| description | VARCHAR(255) NOT NULL | |
| amount | DECIMAL(15,2) NOT NULL | `CHECK (amount > 0)` |
| type | VARCHAR(10) NOT NULL | `INCOME` / `EXPENSE` |
| transaction_date | DATE NOT NULL | |
| user_id | BIGINT NOT NULL FK → users(id) ON DELETE CASCADE | |
| category_id | BIGINT NOT NULL FK → categories(id) | |
| created_at | TIMESTAMP(6) NOT NULL | |

Índice `(user_id, transaction_date DESC)` para listas y dashboard.

Paquetes nuevos (mismas capas que el resto: controller, service, repository,
entity, dto):
- `com.fintrack.category`: `TransactionType` (enum), `Category`,
  `CategoryRepository`, `CategoryResponse(id, name, type)`, `CategoryController`.
- `com.fintrack.transaction`: `Transaction`, `TransactionRepository`,
  `TransactionDtos`, `TransactionService`, `TransactionController`.

## M2 - Autenticación
- Backend: sin cambios en login/JWT. `AuthService.register` publica un evento
  `UserRegisteredEvent` (ver M5).
- Logout: ya existe (borra el token en el frontend; JWT sin estado).
- Frontend: **no se modifica** (decisión del usuario): login y registro siguen
  llevando a `/wallets`. El dashboard está en `/dashboard` (protegido con
  `authGuard`) y desde ahí el menú propio lleva al resto de páginas nuevas.
  Pendiente de decidir un enlace de entrada (ver tasks T5).

## M3 - Movimientos
### API
| Método | Ruta | Cuerpo / query | Respuesta |
|--------|------|----------------|-----------|
| GET | `/api/categories` | `?type=INCOME\|EXPENSE` | 200 `[ { id, name, type } ]` |
| GET | `/api/transactions` | `?type=INCOME\|EXPENSE` (obligatorio), `from`, `to` | 200 `[ TransactionResponse ]`, por fecha desc. |
| POST | `/api/transactions` | `{ description, amount, date, categoryId, type }` | 201 · 400 |
| PUT | `/api/transactions/{id}` | igual que POST | 200 · 400 · 404 |
| DELETE | `/api/transactions/{id}` | — | 204 · 404 |

- `TransactionResponse`: `{ id, description, amount, type, date, category: { id, name } }`.
- `amount` viaja como número JSON (como el saldo de las billeteras); en el
  backend es `BigDecimal` y se valida con `@DecimalMin("0.01")` y
  `@Digits(integer=13, fraction=2)`.
- `@PastOrPresent` en la fecha; `@NotBlank @Size(max=255)` en la descripción.
- La categoría debe existir y ser del mismo `type` → si no, 400
  ("La categoría no corresponde al tipo de movimiento").
- El `userId` sale del JWT (`CurrentUser.id`). Un movimiento de otro usuario →
  404 (igual que las billeteras).
- Crear un `EXPENSE` publica `ExpenseCreatedEvent` (M5).

### Frontend
- `core/finance/` : `transaction.models.ts`, `transaction.service.ts`,
  `category.service.ts` (cachea las categorías con un signal).
- Componentes reutilizables (`shared/`):
  - `MoneyPipe` → `$ 1.234,56` (`Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP' })`
    o el formato que se apruebe);
  - `TransactionForm` (crear/editar; recibe `type`, emite el movimiento);
  - `TransactionList` (tabla en escritorio, tarjetas en móvil; acciones editar/eliminar).
- Páginas `IncomesPage` (`/incomes`) y `ExpensesPage` (`/expenses`): la misma
  estructura con `type` distinto (formulario arriba, lista debajo).

## M4 - Dashboard
### API
`GET /api/dashboard` (todo el historial del usuario) →
```json
{
  "totalIncome": "5000.00",
  "totalExpense": "3200.50",
  "balance": "1799.50",
  "recent": [ TransactionResponse ×5 ],
  "expensesByCategory": [ { "category": "Vivienda", "total": "1500.00" } ]
}
```
- Totales con consultas `SUM ... GROUP BY` en `TransactionRepository`
  (`COALESCE(SUM(amount), 0)`), siempre filtradas por `user_id`.
- `DashboardService` reutiliza las mismas consultas que las herramientas del
  agente (M6) para que las cifras coincidan.

### Frontend
- `DashboardPage` (`/dashboard`, `authGuard`): 3 tarjetas (ingresos, gastos,
  balance; balance negativo en color de error), "Últimos movimientos" y
  `CategoryBarChart`.
- `CategoryBarChart` (componente reutilizable): barras horizontales en
  HTML/CSS, ancho = `total / máximo`; cada barra con su texto (categoría y
  valor), así es legible sin color y para lectores de pantalla (lista `<ul>`).

### Diseño de las páginas privadas
- `AppShell` (layout de las rutas privadas): contenedor colocado **encima del
  cielo** (`position: absolute; top: 0`, como la animación de la spec 003) con
  un menú propio: Dashboard, Ingresos, Gastos, Asistente, y los enlaces ya
  existentes (Wallets, Account, Admin si aplica).
  - Escritorio: menú lateral; móvil (< 720px): barra inferior de pestañas.
  - Contenido en tarjetas blancas con buen contraste sobre el cielo.
- Las rutas privadas nuevas cuelgan de `AppShell` con `authGuard`:
  `/dashboard`, `/incomes`, `/expenses`, `/assistant`.
- No se cambia la navbar global ni las páginas existentes.

## M5 - Notificaciones (Cloudflare Worker + Resend)
### Worker (`cloudflare-worker/`, TypeScript)
- `POST /notify` con `Authorization: Bearer <WORKER_SECRET>`; cualquier otra
  ruta → 404; método distinto → 405; secreto incorrecto → 401.
- Cuerpo:
  - `{ "type": "WELCOME", "to": "...", "name": "..." }`
  - `{ "type": "NEW_EXPENSE", "to": "...", "name": "...", "expense": { "description", "amount", "category", "date" } }`
- Valida el cuerpo (400 si falta algo), arma asunto y HTML (texto escapado) y
  llama a `https://api.resend.com/emails` con `fetch` y `RESEND_API_KEY`.
- Respuestas: 202 si Resend acepta; 502 si Resend falla.
- Secretos con `wrangler secret put RESEND_API_KEY` y `WORKER_SECRET`;
  `EMAIL_FROM` como variable en `wrangler.toml`.
- Archivos: `src/index.ts` (solo el *handler* por defecto: el runtime de Workers
  trata cada exportación del módulo principal como un punto de entrada y no
  arranca si exporta otra cosa), `src/handler.ts` (ruta, secreto, límites,
  respuestas), `src/validate.ts` (cuerpo), `src/email.ts` (plantillas, escape
  HTML, formato de dinero y fecha), `src/resend.ts` (cliente), `src/types.ts`,
  `test/worker.test.ts`, `wrangler.toml`, `vitest.config.ts`, `package.json`,
  `tsconfig.json`, `.dev.vars.example`, `README.md`.
- Extras de seguridad: comparación del secreto sin fuga por tiempos, cuerpo
  máximo de 8 KB (413), asunto sin saltos de línea y sin correos en los logs;
  500 si falta configuración.

### Backend
- `com.fintrack.notification`: `NotificationClient` (`RestClient` a
  `WORKER_URL` con `WORKER_SECRET`, timeout 5 s) y `NotificationListener`.
- `@TransactionalEventListener(phase = AFTER_COMMIT)` + `@Async` (con
  `@EnableAsync`): el correo se pide **después** de guardar y sin bloquear la
  respuesta. Cualquier error se registra en el log y no afecta al usuario.
- Si `WORKER_URL` está vacío (local sin Worker), solo se escribe en el log.

## M6 - Agente IA (Gemini)
### API
`POST /api/assistant/chat` (con JWT) — cuerpo `{ "message": "...", "history": [ { "role": "user|model", "text": "..." } ] }`
(máx. 10 turnos de historial, mensaje ≤ 500 caracteres) → `200 { "answer": "...", "toolsUsed": ["getBalance"] }`.
Errores: 400 validación; 503 si Gemini no responde o falta la clave.

### Funcionamiento
- `com.fintrack.assistant`: `GeminiClient` (REST `models/{model}:generateContent`
  con `RestClient`), `AssistantTools`, `AssistantService`, `AssistantController`.
- Configuración: `GEMINI_API_KEY` (obligatoria para usar el asistente) y
  `GEMINI_MODEL` (por defecto un modelo Flash vigente; se confirma en T0).
- Instrucción de sistema: "Eres el asistente financiero de FinTrack. Responde en
  español, solo con datos obtenidos de las herramientas. Si no hay datos, dilo.
  No puedes crear, editar ni borrar movimientos. La fecha de hoy es {hoy}."
- Herramientas declaradas (`functionDeclarations`):
  - `getBalance(from?: date, to?: date)` → `{ totalIncome, totalExpense, balance, from, to }`;
  - `getExpensesByCategory(from?: date, to?: date, category?: string)` →
    `{ categories: [ { category, total } ], expenses?: [ { description, amount, date } ] }`
    (`expenses` solo si se pide una categoría; máx. 20).
- Bucle: enviar mensaje → si Gemini pide una función, `AssistantTools` la
  ejecuta **con el `userId` del JWT** (los argumentos del modelo solo pueden ser
  fechas y nombre de categoría) → devolver el resultado → repetir, máximo 3
  rondas → respuesta final.
- "Este mes" lo resuelve el modelo con la fecha de hoy de la instrucción de
  sistema y llama a la herramienta con `from`/`to`.
- Las herramientas usan las mismas consultas de M4.

### Frontend
- `AssistantPage` (`/assistant`): chat simple (lista de mensajes, campo y botón
  "Enviar"), botones con las 4 preguntas de ejemplo, estado "Pensando…" y
  mensaje de error si el asistente no está disponible. Mantiene el historial en
  memoria (se pierde al recargar).

## M7 - Despliegue
| Servicio | Plataforma | Cómo | Variables |
|----------|-----------|------|-----------|
| MySQL | Railway | Servicio MySQL del proyecto | (Railway da `MYSQL*`; se mapean a `DB_URL`, `DB_USER`, `DB_PASSWORD`) |
| Backend | Railway | `railway up` desde `backend/` (build Maven, Java 17) | `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `CORS_ALLOWED_ORIGIN`, `GEMINI_API_KEY`, `GEMINI_MODEL`, `WORKER_URL`, `WORKER_SECRET`, `PORT` |
| Frontend | Vercel | `vercel --prod` desde `frontend/` (salida `dist/frontend/browser`, reescritura SPA a `index.html`) | `apiUrl` de producción en `environment.production.ts` |
| Worker | Cloudflare | `wrangler deploy` desde `cloudflare-worker/` | `RESEND_API_KEY`, `WORKER_SECRET` (secretos), `EMAIL_FROM` |

- `server.port=${PORT:3000}` para que Railway asigne el puerto.
- `environment.production.ts` + `fileReplacements` en `angular.json`.
- `vercel.json` con la reescritura de rutas del SPA.
- Documentar en `docs/deployment.md` los pasos, comandos y URLs finales.
- Ningún secreto en el repositorio; `.env` y `.dev.vars` en `.gitignore`.

---

## Pruebas
### Backend (`./mvnw test`, sin base de datos: Mockito + `@WebMvcTest`)
- `CategoryControllerTest`: lista por tipo; sin token → 401.
- `TransactionServiceTest`: crear guarda con el `userId` del token; categoría de
  otro tipo → 400; movimiento ajeno → 404 al editar y borrar; crear un gasto
  publica `ExpenseCreatedEvent`; crear un ingreso no lo publica.
- `TransactionControllerTest`: 201/200/204/400/404/401; validaciones (valor 0,
  negativo, 3 decimales, fecha futura, descripción vacía); `amount` en JSON
  como string decimal.
- `DashboardServiceTest`: totales, balance (incluido negativo y sin
  movimientos = 0), 5 recientes, gastos por categoría ordenados.
- `DashboardControllerTest`: forma del JSON; sin token → 401.
- `NotificationClientTest` (`MockRestServiceServer`): envía cabecera y cuerpo
  correctos; un error del Worker no lanza excepción; sin `WORKER_URL` no llama.
- `NotificationListenerTest`: `UserRegisteredEvent` → WELCOME;
  `ExpenseCreatedEvent` → NEW_EXPENSE.
- `AuthServiceTest` (además): el registro publica `UserRegisteredEvent`.
- `AssistantToolsTest`: `getBalance` y `getExpensesByCategory` usan siempre el
  `userId` recibido del servicio (nunca de los argumentos); filtro de categoría
  y de fechas; categoría inexistente → resultado vacío, no error.
- `AssistantServiceTest` (`GeminiClient` simulado): respuesta directa sin
  herramientas; una llamada a herramienta y respuesta final; dos herramientas;
  corta a las 3 rondas; Gemini caído → 503.
- `GeminiClientTest` (`MockRestServiceServer`): arma `contents`, `tools` y la
  instrucción de sistema; envía la clave en la cabecera `x-goog-api-key`.
- `AssistantControllerTest`: 200; mensaje vacío o > 500 → 400; sin token → 401.
- Migraciones: arrancar el backend contra MySQL local (hecho: V4 y V5 aplicadas y
  CRUD, dashboard y aislamiento entre usuarios probados por API).

### Worker (`npm test`, Vitest, `fetch` simulado)
- `POST /notify` con secreto correcto y WELCOME → llama a Resend con el asunto
  y destinatario correctos → 202.
- NEW_EXPENSE incluye descripción, valor y categoría escapados en el HTML.
- Sin secreto o secreto incorrecto → 401; cuerpo inválido → 400; otra ruta →
  404; GET → 405; Resend responde error → 502.

### Frontend (`ng test`, HttpClient simulado)
- `transaction.service.spec.ts` y `category.service.spec.ts`: URLs, métodos y cuerpos.
- `money.pipe.spec.ts`: formato, cero y negativos.
- `transaction-form.spec.ts`: validaciones (valor > 0, fecha no futura,
  categoría obligatoria y solo del tipo), modo editar precargado.
- `transaction-list.spec.ts`: muestra filas, editar emite el movimiento,
  eliminar pide confirmación.
- `incomes.page.spec.ts` / `expenses.page.spec.ts`: lista, crea, edita, borra.
- `dashboard.page.spec.ts`: tarjetas con totales, balance negativo marcado,
  últimos movimientos, mensaje sin gastos.
- `category-bar-chart.spec.ts`: barras ordenadas y ancho proporcional.
- `assistant.page.spec.ts`: envía mensaje y muestra respuesta, preguntas de
  ejemplo, "Pensando…", error 503.
- `app-shell.spec.ts`: menú con Dashboard, Ingresos, Gastos, Asistente.
- `login.page.spec.ts` / `signup.page.spec.ts` / `auth.guard.spec.ts`: ahora
  navegan a `/dashboard`.
- Todas las pruebas existentes siguen pasando.

### Verificación manual
- Local completo (MySQL + backend + frontend + `wrangler dev`): flujo de
  registro → correo → ingresos/gastos → dashboard → asistente con las 4
  preguntas (comparar cifras con el dashboard).
- Dos usuarios: ninguno ve datos del otro (lista, dashboard y asistente).
- Producción: el mismo flujo en las URLs de Vercel/Railway; reiniciar el
  backend en Railway y comprobar que los datos siguen.
