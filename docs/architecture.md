# Arquitectura

```
┌──────────────────────┐   HTTP + JSON    ┌──────────────────────┐   JDBC   ┌───────────┐
│ Frontend (Angular)   │ ───────────────▶ │ Backend (Spring Boot)│ ───────▶ │  MySQL 8  │
│ localhost:4200       │  Authorization:  │ localhost:3000/api   │          │ :3306     │
│                      │  Bearer <JWT>    │                      │          │ fintrack  │
└──────────────────────┘                  └──────────────────────┘          └───────────┘
```

## Base de datos (MySQL)
- Base `fintrack`, usuario de aplicación propio (`fintrack_app`) con permisos
  solo sobre esa base; nunca se usa `root`.
- Credenciales por variables de entorno (`DB_URL`, `DB_USER`, `DB_PASSWORD`),
  nunca escritas en el repositorio.
- **Persistencia**: el esquema lo gestiona Flyway; Hibernate solo valida
  (`spring.jpa.hibernate.ddl-auto=validate`). Así los datos no se pierden al
  reiniciar el backend.
- **Seguridad de contraseñas**: cada usuario guarda solo el hash BCrypt
  (`password_hash`) de su contraseña, nunca el texto plano. El hash incluye
  su propia sal aleatoria por usuario.

## Backend (API REST en Java)
- Spring Boot en el puerto **3000**; todas las rutas bajo `/api`.
- Capas por funcionalidad:
  `controller` (HTTP) → `service` (reglas de negocio) → `repository` (JPA) → MySQL.
- Paquete raíz: `com.fintrack`.
- **Autenticación con JWT** (spec 001):
  - `POST /api/auth/register` y `POST /api/auth/login` son públicos.
  - El login devuelve un JWT firmado (HS256, secreto en `JWT_SECRET`, expiración configurable).
  - El resto de rutas exige `Authorization: Bearer <token>`; el backend saca el
    usuario del token y filtra todos los datos por él.
  - Roles `USER` y `ADMIN` (claim `role` del JWT). `/api/admin/**` solo para
    `ADMIN`; el primer administrador se crea al arrancar con `ADMIN_EMAIL` y
    `ADMIN_PASSWORD`.
- Sin estado de sesión en el servidor (`SessionCreationPolicy.STATELESS`).
- **CORS** habilitado solo para el origen `http://localhost:4200`.
- Errores con formato JSON uniforme: `{ "error": "mensaje" }`.

## Frontend (Angular)
- Angular standalone con TypeScript; el CLI usa Vite como servidor de desarrollo.
- Puerto **4200**; llama a `http://localhost:3000/api` (valor en `environment.ts`).
- `HttpClient` configurado en `app.config.ts`.
- Spec 001 añadirá: servicio de autenticación, guarda de rutas e interceptor
  que añade el JWT a cada petición.
- GSAP para animaciones; respetan `prefers-reduced-motion`.

## Estructura del repositorio
```
fintrack/
├── backend/    # Spring Boot (Maven)
├── frontend/   # Angular
└── docs/       # Documentación y specs
```
