# Tasks 005 - Complete Body

Spec: `spec.md`. Plan: `plan.md`.
Una task a la vez. Marcar con [x] solo cuando sus pruebas pasan.
No pasar al siguiente módulo sin terminar y verificar el actual.

## Antes de empezar
- [x] T0. Resolver las 10 decisiones pendientes de `spec.md` (PostgreSQL, Java 21,
      ADMIN, billeteras, carpetas, navegación privada, dominio de Resend,
      cuentas de despliegue, dependencias nuevas, spec 004) y ajustar `plan.md`
      si alguna respuesta difiere de lo recomendado.
      Cerrada (2026-12-08): decisiones resueltas por el usuario (MySQL, Java 17, solo
      páginas nuevas). Quedan para el despliegue: dominio de Resend y cuentas.

## M0 - Base técnica
- [x] T1. Propiedades nuevas en `application.properties` (`CORS_ALLOWED_ORIGIN`,
      `server.port=${PORT:3000}`, Worker y Gemini por variables de entorno);
      se mantienen MySQL y Java 17.
      Prueba: `./mvnw test` pasa.
- [x] T2. Docs: `product.md` y `backend/README.md` (variables nuevas).

## M1 - Base de datos
- [x] T3. `V4__create_categories.sql` con las 10 categorías y
      `V5__create_transactions.sql`; entidades `Category`, `Transaction`, enum
      `TransactionType` y repositorios (incluidas las consultas de sumas).
      Prueba: el backend arranca y valida el esquema; `./mvnw test` pasa.
- [x] T4. `GET /api/categories?type=`.
      Prueba: `CategoryControllerTest`.

## M2 - Autenticación
- [x] T5. Enlace de entrada al dashboard: **pendiente de decisión**, porque el
      usuario pidió no modificar el frontend existente (login lleva a
      `/wallets` y la navbar no tiene enlace a `/dashboard`).
      Hecho (2026-12-08): enlace "Dashboard" en la navbar con sesión, antes de
      "Wallets". Prueba: `navbar.spec.ts` (2 nuevas).

## M3 - Movimientos
- [x] T6. Backend: `TransactionService` y `TransactionController` (CRUD,
      validaciones, categoría del mismo tipo, 404 ajeno).
      Pruebas: `TransactionServiceTest`, `TransactionControllerTest`.
- [x] T7. Frontend base: modelos, `TransactionService`, `CategoryService`,
      `MoneyPipe`.
      Pruebas: `transaction.service.spec.ts`, `category.service.spec.ts`, `money.pipe.spec.ts`.
- [x] T8. `AppShell` (layout privado encima del cielo, menú lateral / barra
      inferior) y rutas `/dashboard`, `/incomes`, `/expenses`, `/assistant`.
      Prueba: `app-shell.spec.ts`.
- [x] T9. Componentes `TransactionForm` y `TransactionList`.
      Pruebas: `transaction-form.spec.ts`, `transaction-list.spec.ts`.
- [x] T10. Páginas `/incomes` y `/expenses`.
      Pruebas: `incomes.page.spec.ts`, `expenses.page.spec.ts`.

## M4 - Dashboard
- [x] T11. Backend: `DashboardService` y `GET /api/dashboard`.
      Pruebas: `DashboardServiceTest`, `DashboardControllerTest`.
- [x] T12. Frontend: `CategoryBarChart` y `DashboardPage`.
      Pruebas: `category-bar-chart.spec.ts`, `dashboard.page.spec.ts`.
- [x] T13. Verificación manual de M1–M4 en local (dos usuarios, datos tras reiniciar).
      Hecho por API contra MySQL local (migraciones V4/V5, CRUD, dashboard,
      aislamiento entre dos usuarios: 404). Falta revisarlo en el navegador.
      Hecho (2026-12-08): además, prueba de punta a punta (24/24) con dos usuarios y
      revisión en el navegador (dashboard con datos reales).

## M5 - Notificaciones
- [x] T14. Dependencias aprobadas (`wrangler`, `typescript`, `vitest`, solo de desarrollo).
      Proyecto `cloudflare-worker/` (TypeScript, Wrangler, Vitest):
      `POST /notify`, autenticación con `WORKER_SECRET`, plantillas WELCOME y
      NEW_EXPENSE, cliente de Resend, README.
      Prueba: `npm test` en `cloudflare-worker/`.
- [x] T15. Backend: eventos `UserRegisteredEvent` y `ExpenseCreatedEvent`,
      `NotificationListener` (`AFTER_COMMIT` + `@Async`) y `NotificationClient`.
      Pruebas: `NotificationClientTest`, `NotificationListenerTest`,
      `AuthServiceTest` y `TransactionServiceTest` (eventos).
- [x] T16. Verificación manual con `wrangler dev`: llega el correo al
      registrarse y al crear un gasto; con el Worker apagado todo se guarda igual.
      Hecho con clave de Resend falsa: el backend llama al Worker (`wrangler dev`),
      el Worker valida y llama a Resend (502 por la clave falsa) y el registro y
      el gasto se guardan igual (201). Con la clave real (2026-12-08) Resend
      aceptó los dos correos (202, enviados a `delivered@resend.dev`). Falta
      verlos llegar a un buzón propio registrándose desde la app.
      Hecho (2026-12-08) con la clave real de Resend: 4 avisos (2 bienvenidas, 2
      gastos) a direcciones de prueba `delivered+…@resend.dev`, todos 202.

## M6 - Agente IA
- [x] T17. Backend: `GeminiClient`, `AssistantTools` (`getBalance`,
      `getExpensesByCategory`), `AssistantService` (bucle máx. 3 rondas) y
      `POST /api/assistant/chat`.
      Pruebas: `GeminiClientTest`, `AssistantToolsTest`, `AssistantServiceTest`,
      `AssistantControllerTest`.
- [x] T18. Frontend: `AssistantPage` con chat, preguntas de ejemplo, "Pensando…" y error.
      Prueba: `assistant.page.spec.ts`.
- [ ] T19. **Pendiente de `GEMINI_API_KEY`.** Verificación manual con clave real: las 4 preguntas de ejemplo
      responden con las cifras del dashboard; otro usuario no ve esos datos.

## M7 - Despliegue (cada paso se confirma contigo antes de ejecutarlo)
- [x] T20. Preparación: `environment.production.ts`, `fileReplacements`,
      `vercel.json`, variables documentadas, `.gitignore` de secretos.
      Prueba: `ng build` de producción y `./mvnw package` sin errores.
      Hecho (2026-12-08): `frontend/vercel.json` (build y rutas a `index.html`),
      `.gitignore` raíz para secretos; `npm run build:prod` y `./mvnw package` sin
      errores.
- [x] T21. Railway: proyecto, MySQL y backend con sus variables (`railway up`).
      Hecho en Azure en lugar de Railway (2026-12-09): MySQL Flexible B1ms y App
      Service B1 (Java 17) en Chile Central; ver `docs/deployment.md`.
- [ ] T22. Cloudflare: secretos y `wrangler deploy`; `WORKER_URL` en Railway.
- [x] T23. Vercel: `vercel --prod`; `CORS_ALLOWED_ORIGIN` en Railway con la URL de Vercel.
      Hecho en Azure en lugar de Vercel (2026-12-09): sitio estático de Azure
      Storage; `CORS_ALLOWED_ORIGIN` con su URL.
- [x] T24. `docs/deployment.md` con pasos, comandos y URLs finales.
      Completado (2026-12-09) con las URLs reales de Azure.
      Borrador hecho (2026-12-08): `docs/deployment.md` con pasos y comandos; faltan
      las URLs finales (al desplegar).

## Cierre
- [x] T25. `./mvnw test`, `ng test`, `npm test` (Worker) y builds sin errores.
      Hecho (2026-12-08): backend 145, frontend 136, Worker 14, agente CrewAI 33; builds
      sin errores.
- [x] T26. Verificación en producción (lista de `plan.md` → Pruebas →
      Hecho (2026-12-09): API 24/24 y navegador 33/33 sobre las URLs públicas.
      Pendientes fuera de esta task: correos (T22) y asistente (clave Gemini).
      Verificación manual) y marcar los criterios de aceptación de `spec.md`.
