# Tasks 001 - Login

Spec: `spec.md`. Plan: `plan.md`.
Una task a la vez. Marcar con [x] solo cuando sus pruebas pasan.

## Base de datos
- [x] T1. Migraciones `V2__create_users.sql` (con columna `role`) y
      `V3__create_wallets.sql`; entidades JPA `User` (con enum `Role`) y
      `Wallet` con sus repositorios.
      Prueba: el backend arranca con `ddl-auto=validate` (manual) y `./mvnw test` pasa.

## Backend
- [x] T2. JWT: `JwtConfig` (HS256, `JWT_SECRET`, expiración) y `TokenService`
      con claim `role`; `SecurityConfig` usa `oauth2ResourceServer`, convierte
      `role` en `ROLE_*`, abre `/api/auth/**` y exige `ADMIN` en `/api/admin/**`.
      Prueba: `TokenServiceTest`.
- [x] T3. `ApiExceptionHandler` con errores `{ "error": "..." }` para 400, 401,
      403, 404 y 409.
      Prueba: cubierta en los tests de controladores.
- [x] T4. Registro y login: `AuthService` y `AuthController` (registro siempre `USER`).
      Pruebas: `AuthServiceTest`, `AuthControllerTest`.
- [x] T5. Cuenta: `UserService` y `UserController` (`GET/PUT/DELETE /api/users/me`).
      Pruebas: `UserServiceTest`, `UserControllerTest`.
- [x] T6. Billeteras: `WalletService` y `WalletController` (crear, listar, unlock).
      Pruebas: `WalletServiceTest`, `WalletControllerTest`.
- [x] T7. Primer administrador: `AdminBootstrap` con `ADMIN_EMAIL` y `ADMIN_PASSWORD`.
      Prueba: `AdminBootstrapTest`.
- [x] T8. Administración: `AdminService` y `AdminController`
      (`GET /api/admin/users`, `PUT` y `DELETE /api/admin/users/{id}`, regla del
      último admin).
      Pruebas: `AdminServiceTest`, `AdminControllerTest`.

## Frontend
- [x] T9. Estilo global: variables de color sky-blue / cloud-white en `styles.css`.
- [x] T10. Navbar con "fintrack", "Log in", "Sign up" y efecto de ola al hover
       (respetando `prefers-reduced-motion`).
       Prueba: `navbar.spec.ts` (estado sin sesión).
- [x] T11. Router (`app.routes.ts`) con `/`, `/login`, `/signup`, `/wallets`,
       `/account`, `/admin/users`; la home actual pasa a ser la ruta `/`.
       Prueba: `app.spec.ts` sigue pasando.
- [x] T12. `AuthService` (con `role`), `authInterceptor`, `authGuard` y `adminGuard`.
       Pruebas: `auth.service.spec.ts`, `auth.interceptor.spec.ts`,
       `auth.guard.spec.ts`, `admin.guard.spec.ts`.
- [x] T13. Páginas `/login` y `/signup`; navbar con sesión (nombre, "Log out" y
       "Admin" solo para administradores).
       Pruebas: `login.page.spec.ts`, `signup.page.spec.ts`, `navbar.spec.ts` (con sesión).
- [x] T14. Página `/wallets`: listar, crear y abrir con contraseña.
       Prueba: `wallets.page.spec.ts`.
- [x] T15. Página `/account`: ver, actualizar y eliminar la cuenta.
       Prueba: `account.page.spec.ts`.
- [x] T16. Página `/admin/users`: listar, editar (nombre, correo, rol) y
       eliminar usuarios con confirmación.
       Prueba: `admin-users.page.spec.ts`.

## Cierre
- [x] T17. Documentar `JWT_SECRET`, `JWT_EXPIRATION_MINUTES`, `ADMIN_EMAIL` y
       `ADMIN_PASSWORD` en `backend/README.md`.
- [x] T18. Verificación manual (dos usuarios, admin, hashes en MySQL,
       persistencia tras reiniciar, efecto de ola) y marcar los criterios de
       aceptación de `spec.md`.
      Avance (2026-12-08): dos usuarios temporales por API contra MySQL; contraseñas
      guardadas con BCrypt (2/2 en la base); aislamiento (404 al abrir la
      billetera de otro); datos que persisten entre reinicios. Administrador (2026-12-08): creado al arrancar con
      ADMIN_EMAIL/ADMIN_PASSWORD temporales; lista usuarios, borra uno, un USER
      recibe 403; página /admin/users y enlace Admin en el navegador (5/5 + 1/1).
      Se borró al terminar. El "efecto de ola" fue reemplazado (spec 006,
      T13).
