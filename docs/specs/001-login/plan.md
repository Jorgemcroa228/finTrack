# Plan 001 - Login

Spec: `spec.md`. No se agregan dependencias nuevas: todo usa lo aprobado en
`docs/tech-stack.md` (Spring Security, oauth2-resource-server, Flyway, Angular
Router, GSAP).

## Base de datos (Flyway)
`V2__create_users.sql`
| Columna | Tipo | Notas |
|---------|------|-------|
| id | BIGINT PK AUTO_INCREMENT | |
| name | VARCHAR(100) NOT NULL | |
| email | VARCHAR(255) NOT NULL UNIQUE | Se guarda en minúsculas |
| password_hash | VARCHAR(100) NOT NULL | BCrypt |
| role | VARCHAR(10) NOT NULL DEFAULT 'USER' | `USER` o `ADMIN` (enum `Role` en Java) |
| created_at | TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP | |

`V3__create_wallets.sql`
| Columna | Tipo | Notas |
|---------|------|-------|
| id | BIGINT PK AUTO_INCREMENT | |
| user_id | BIGINT NOT NULL FK → users(id) ON DELETE CASCADE | |
| name | VARCHAR(100) NOT NULL | Único por usuario |
| password_hash | VARCHAR(100) NOT NULL | BCrypt |
| balance | DECIMAL(15,2) NOT NULL DEFAULT 0 | Se maneja como `BigDecimal` |
| created_at | TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP | |

## Backend
Paquetes por funcionalidad: `auth`, `user`, `admin`, `wallet`, `config`, `common`.

### JWT (`config/JwtConfig`, `auth/TokenService`)
- `JwtEncoder`/`JwtDecoder` de Spring (Nimbus) con HS256.
- Secreto en la variable `JWT_SECRET` (mínimo 32 bytes); expiración en
  `JWT_EXPIRATION_MINUTES` (por defecto 60).
- Claims: `sub` = id del usuario, `name`, `role`, `iat`, `exp`.
- `SecurityConfig` pasa a `oauth2ResourceServer(jwt)` con un
  `JwtAuthenticationConverter` que convierte el claim `role` en la autoridad
  `ROLE_USER` o `ROLE_ADMIN`. Rutas públicas: `/api/sunny`, `/api/auth/**`.
  `/api/admin/**` exige `hasRole("ADMIN")`. Todo lo demás exige `Bearer`.
- Si un administrador cambia el rol de alguien, el cambio aplica en su próximo
  login (el token actual dura como máximo `JWT_EXPIRATION_MINUTES`).

### Primer administrador (`admin/AdminBootstrap`)
- `ApplicationRunner` que al arrancar, si existen `ADMIN_EMAIL` y
  `ADMIN_PASSWORD` y no hay ningún `ADMIN` en la base, crea ese usuario con rol
  `ADMIN` (o promueve al usuario con ese correo si ya existe).
- Si ya hay un administrador no hace nada; si faltan las variables solo escribe
  un aviso en el log.

### Endpoints
| Método | Ruta | Cuerpo | Respuesta |
|--------|------|--------|-----------|
| POST | `/api/auth/register` | `{ name, email, password }` | 201 `{ token, user }` · 400 · 409 |
| POST | `/api/auth/login` | `{ email, password }` | 200 `{ token, user }` · 401 |
| GET | `/api/users/me` | — | 200 `{ id, name, email }` |
| PUT | `/api/users/me` | `{ name?, email?, newPassword?, currentPassword }` | 200 `{ token, user }` (token nuevo porque el nombre va dentro) · 403 si `currentPassword` no coincide · 409 |
| DELETE | `/api/users/me` | `{ currentPassword }` | 204 · 403 · 409 (último admin) |
| GET | `/api/wallets` | — | 200 `[ { id, name } ]` (sin saldo) |
| POST | `/api/wallets` | `{ name, password }` | 201 `{ id, name }` · 409 si el nombre se repite |
| POST | `/api/wallets/{id}/unlock` | `{ password }` | 200 `{ id, name, balance }` · 403 · 404 |
| GET | `/api/admin/users` | — | 200 `[ { id, name, email, role, createdAt, walletCount } ]` · 403 |
| PUT | `/api/admin/users/{id}` | `{ name?, email?, role? }` | 200 · 403 · 404 · 409 (correo repetido o último admin) |
| DELETE | `/api/admin/users/{id}` | — | 204 · 403 · 404 · 409 (último admin) |

- `user` incluye `{ id, name, email, role }` y nunca `password_hash`.
- Los endpoints de administración nunca devuelven saldos ni hashes y no
  permiten cambiar contraseñas de otros usuarios.
- El id del usuario sale siempre del JWT, nunca del cuerpo ni de la URL.
- Una billetera de otro usuario responde 404 (no se revela que existe).
- Validación con `@Valid` (correo válido, contraseña ≥ 8, nombres no vacíos).
- `common/ApiExceptionHandler` devuelve errores como `{ "error": "mensaje" }`.
- Login incorrecto: mismo mensaje tanto si el correo no existe como si la
  contraseña falla.
- **401 solo significa "sesión no válida"** (token ausente, caducado o login
  fallido). Una contraseña de confirmación incorrecta con sesión válida
  (billetera, actualizar o borrar cuenta) responde **403**, para que el
  frontend no cierre la sesión por un error de escritura.
- Si `JWT_SECRET` no está definido se usa un secreto aleatorio (las sesiones se
  pierden al reiniciar); si es más corto de 32 caracteres el backend no arranca.

## Frontend
### Estilo global (`styles.css`)
- Variables CSS: `--sky-blue: #87CEEB`, `--sky-blue-light: #BFE6F5`,
  `--sky-blue-text: #075985`, `--sky-blue-dark: #0C4A6E`, `--cloud-white: #F8FAFC`.
- Navbar con fondo sky-blue; botones cloud-white con texto `--sky-blue-text`.
- Fondo de página cloud-white; acentos sky-blue.

### Navbar (`layout/navbar`)
- Izquierda: "fintrack" (enlace a `/`).
- Derecha sin sesión: botones "Log in" y "Sign up".
- Derecha con sesión: nombre del usuario, enlaces "Wallets" y "Account", y "Log out".
  Si el usuario es `ADMIN`, además el enlace "Admin".
- Botones: texto sky-blue sobre caja cloud-white con borde sky-blue.
- **Efecto de ola** (clase global `.wave-btn`) al hover/focus: `::before` es el
  agua sky-blue-light que sube desde abajo y `::after` la cresta ondulada (SVG
  repetido) que viaja encima y rueda en horizontal. Solo CSS; con
  `prefers-reduced-motion: reduce` solo cambia el color de fondo.

### Rutas (`app.routes.ts`, Angular Router)
| Ruta | Página | Acceso |
|------|--------|--------|
| `/` | Home ("fintrack" + "API: ok", lo actual) | Pública |
| `/login` | LoginPage | Solo sin sesión |
| `/signup` | SignupPage | Solo sin sesión |
| `/wallets` | WalletsPage | `authGuard` |
| `/account` | AccountPage | `authGuard` |
| `/admin/users` | AdminUsersPage (tabla con editar y eliminar, con confirmación) | `authGuard` + `adminGuard` |

### Servicios
- `AuthService`: `register`, `login`, `logout`; guarda el token en
  `localStorage`; expone `currentUser` como signal; descarta el token si expiró.
- `guestGuard`: con sesión, `/login` y `/signup` redirigen a `/wallets`.
- `authInterceptor`: añade `Authorization: Bearer <token>` a las peticiones a la
  API y, ante un 401, cierra la sesión y lleva a `/login`.
- `authGuard`: sin sesión redirige a `/login`.
- `adminGuard`: si `currentUser().role !== 'ADMIN'` redirige a `/`. (Es solo
  comodidad visual: la protección real está en el backend.)
- `UserService` (`/users/me`), `WalletService` (`/wallets`) y
  `AdminService` (`/admin/users`).

### Formularios
- Reactive Forms con validación igual a la del backend y mensajes de error bajo
  cada campo. El botón de enviar se desactiva mientras se espera respuesta.

## Pruebas
### Backend (`./mvnw test`, sin MySQL: servicios con Mockito y controladores con `@WebMvcTest`)
- `TokenServiceTest`: el token contiene `sub` y `exp`; un token expirado o con
  otra firma es rechazado.
- `AuthServiceTest`: registro guarda el hash (no la contraseña); correo
  repetido lanza conflicto; login correcto devuelve token; contraseña
  incorrecta y correo inexistente fallan igual.
- `AuthControllerTest`: 201/400/409 en register; 200/401 en login.
- `UserServiceTest`: actualizar exige `currentPassword`; cambiar a un correo
  usado da conflicto; eliminar con contraseña correcta borra al usuario.
- `UserControllerTest`: sin token → 401; con token → `GET/PUT/DELETE /me`
  funcionan y la respuesta no incluye `password_hash`.
- `WalletServiceTest`: crear guarda hash y saldo 0; nombre repetido da
  conflicto; unlock con contraseña correcta devuelve saldo, incorrecta falla,
  billetera ajena da no encontrada.
- `WalletControllerTest`: sin token → 401; listar no incluye saldo; códigos
  201/409/200/401/404.
- `TokenServiceTest` (además): el token incluye el claim `role`.
- `AdminBootstrapTest`: crea el admin si no hay ninguno; no hace nada si ya
  existe; solo avisa si faltan las variables; promueve un usuario existente.
- `AdminServiceTest`: lista con `walletCount`; actualizar nombre/correo/rol;
  correo repetido da conflicto; eliminar o degradar al último admin da conflicto.
- `AdminControllerTest`: sin token → 401; con `ROLE_USER` → 403; con
  `ROLE_ADMIN` → 200/204; la respuesta no incluye hash ni saldo.
- `AuthServiceTest` (además): el registro siempre crea rol `USER`, aunque el
  cuerpo traiga `role`.

### Frontend (`ng test`, HttpClient simulado)
- `navbar.spec.ts`: sin sesión muestra "fintrack", "Log in" y "Sign up"; con
  sesión muestra el nombre y "Log out"; "Log out" cierra la sesión.
- `auth.service.spec.ts`: login guarda el token y `currentUser`; logout lo
  borra; un token expirado no cuenta como sesión.
- `auth.interceptor.spec.ts`: añade el header `Bearer`; un 401 cierra sesión.
- `auth.guard.spec.ts`: sin sesión redirige a `/login`.
- `login.page.spec.ts` y `signup.page.spec.ts`: validación de campos, envío
  correcto navega a `/wallets`, error del backend muestra el mensaje.
- `wallets.page.spec.ts`: lista, crea y abre una billetera mostrando el saldo;
  contraseña incorrecta muestra el error.
- `account.page.spec.ts`: muestra los datos, actualiza y elimina la cuenta.
- `admin.guard.spec.ts`: un `USER` es redirigido a `/`; un `ADMIN` pasa.
- `navbar.spec.ts` (además): "Admin" aparece solo para `ADMIN`.
- `admin-users.page.spec.ts`: lista usuarios, edita uno, elimina tras
  confirmar y muestra el error 409 del último admin.

### Verificación manual
- Registrar dos usuarios; cada uno ve solo sus billeteras.
- Arrancar con `ADMIN_EMAIL`/`ADMIN_PASSWORD`, entrar como admin, ver
  `/admin/users`, promover a un usuario y comprobar que tras su login ve "Admin".
- Revisar en MySQL que `password_hash` contiene hashes `$2a$...`.
- Reiniciar el backend y comprobar que usuarios y billeteras siguen ahí.
- Ver el efecto de ola en el navegador.
