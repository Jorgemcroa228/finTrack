# Tasks 000 - Arquitectura del proyecto

Spec: `spec.md`. Plan: `000-arquitecture/plan.md`.
Una task a la vez. Marcar con [x] solo cuando sus pruebas pasan.

## Base de datos
- [x] T1. Documentar en `backend/README.md` el script SQL que crea la base
      `fintrack` y el usuario `fintrack_app`, y las variables de entorno
      `DB_URL`, `DB_USER`, `DB_PASSWORD`.

## Backend
- [x] T2. Crear `/backend` (Spring Boot 4.2, Java 17, Maven, dependencias de
      tech-stack.md) con `server.port=3000`, datasource por variables de entorno,
      `ddl-auto=validate` y Flyway con `V1__init.sql`.
      Prueba: `./mvnw test` corre (aunque aún no haya pruebas propias).
- [x] T3. `SunnyController` con `GET /api/sunny` → `{ "status": "ok" }`.
      Prueba: `SunnyControllerTest`.
- [x] T4. `SecurityConfig` (rutas públicas, STATELESS, CORS para
      `localhost:4200`, bean BCrypt).
      Pruebas: `SecurityConfigTest` y `PasswordEncoderTest`.
- [x] T5. Verificación manual: el backend arranca contra MySQL y los datos
      persisten tras reiniciar.

## Frontend
- [x] T6. Crear `/frontend` con `ng new` (standalone, sin SSR), `environment.ts`
      con `apiUrl = 'http://localhost:3000/api'` y `provideHttpClient()` en
      `app.config.ts`.
      Prueba: `ng test` corre con el spec por defecto.
- [x] T7. `ApiService.getSunny()`.
      Prueba: `api.service.spec.ts`.
- [x] T8. `AppComponent` muestra "fintrack" y "API: ok" / "API: error".
      Prueba: `app.spec.ts`.
- [x] T9. Instalar GSAP y animar la entrada del título, respetando
      `prefers-reduced-motion`.
      Prueba: `app.spec.ts` sigue pasando.

## Cierre
- [x] T10. Verificación manual de punta a punta: con ambos proyectos levantados,
      `http://localhost:4200` muestra "fintrack" y "API: ok".
- [x] T11. Marcar en `spec.md` los criterios de aceptación cumplidos:
  - [x] `GET http://localhost:3000/api/sunny` responde `{ "status": "ok" }` (T3)
  - [x] `http://localhost:4200` muestra "fintrack" (T8)
  - [x] La página muestra "API: ok" leyendo `/api/sunny` (T8, T10)
  - [x] Backend y frontend tienen pruebas unitarias y pasan (T3, T4, T7, T8)
