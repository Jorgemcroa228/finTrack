# Plan 000 - Arquitectura del proyecto

Spec: `docs/specs/spec.md` (000). Objetivo: backend y frontend arrancando,
comunicándose, y el backend conectado a MySQL con datos persistentes.

> Login, JWT y la tabla de usuarios quedan para la spec 001. Aquí solo se deja
> la base preparada (Spring Security con CORS y BCrypt configurado).

## Base de datos
- Crear la base `fintrack` y el usuario `fintrack_app` con permisos solo sobre
  ella (script documentado en `backend/README.md`, se ejecuta a mano una vez).
- Flyway con una migración inicial `V1__init.sql` (vacía o con comentario), para
  que exista `flyway_schema_history` y el esquema quede versionado desde el inicio.

## Backend
- Crear `/backend` con Spring Boot 4.2, Java 17, Maven y las dependencias de
  `docs/tech-stack.md`.
- `application.properties`:
  - `server.port=3000`
  - datasource desde `DB_URL`, `DB_USER`, `DB_PASSWORD`
  - `spring.jpa.hibernate.ddl-auto=validate` (nunca `create` ni `create-drop`)
- `SunnyController`: `GET /api/sunny` → `200 { "status": "ok" }`.
- `SecurityConfig`:
  - `/api/sunny` público; el resto autenticado (se ampliará en 001).
  - Sesión `STATELESS`, CSRF desactivado (API sin cookies).
  - CORS solo para `http://localhost:4200`, métodos GET/POST/PUT/DELETE/OPTIONS,
    cabeceras `Authorization` y `Content-Type`.
  - Bean `PasswordEncoder` = `BCryptPasswordEncoder`.

## Frontend
- Crear `/frontend` con `ng new` (standalone, sin SSR, TypeScript estricto).
- `environment.ts` con `apiUrl = 'http://localhost:3000/api'`.
- Configurar `provideHttpClient()` en `app.config.ts`.
- `ApiService.getSunny()` llama a `${apiUrl}/sunny`.
- `AppComponent` muestra el título "fintrack" y "API: ok" con la respuesta;
  si la llamada falla muestra "API: error".
- Instalar GSAP y animar la entrada del título (fade + desplazamiento corto);
  sin animación si `prefers-reduced-motion: reduce`.

## Pruebas
### Backend (`./mvnw test`)
- `SunnyControllerTest` (`@WebMvcTest`): `GET /api/sunny` devuelve 200 y
  `{ "status": "ok" }` sin token.
- `SecurityConfigTest`:
  - Petición con `Origin: http://localhost:4200` recibe
    `Access-Control-Allow-Origin: http://localhost:4200`.
  - Petición con otro origen (`http://evil.com`) es rechazada por CORS.
  - Una ruta no pública sin token devuelve 401.
- `PasswordEncoderTest`: el hash BCrypt no es igual a la contraseña, dos hashes
  de la misma contraseña son distintos y `matches()` devuelve true.

### Frontend (`ng test`)
- `api.service.spec.ts` (con `HttpTestingController`): `getSunny()` hace
  `GET http://localhost:3000/api/sunny`.
- `app.spec.ts` (HttpClient simulado):
  - muestra el texto "fintrack";
  - con respuesta `{ status: "ok" }` muestra "API: ok";
  - con error HTTP muestra "API: error".

### Verificación manual (no unitaria)
- Con MySQL arrancado, el backend inicia sin errores y crea
  `flyway_schema_history`; tras parar y volver a arrancar, la tabla y su
  contenido siguen ahí (persistencia).
- Abrir `http://localhost:4200` con ambos proyectos levantados y ver "API: ok".
