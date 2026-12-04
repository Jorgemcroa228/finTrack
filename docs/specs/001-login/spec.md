# 001 - Login

## Objetivo
Que varias personas puedan registrarse, iniciar sesión con JWT, gestionar su
cuenta y crear billeteras protegidas con contraseña. La página usa una barra de
navegación con los colores sky-blue y cloud-white.

## Historias
### Navegación y estilo
- Como visitante, quiero ver una navbar con "fintrack" a la izquierda y
  "Log in" y "Sign up" a la derecha, para entrar o crear una cuenta.
- Como visitante, quiero que al pasar el mouse sobre "Log in" o "Sign up" se vea
  un efecto de ola en un azul más claro, para saber que puedo pulsarlos.

### Cuenta
- Como visitante, quiero registrarme (Sign up) con nombre, correo y contraseña.
- Como usuario, quiero iniciar sesión (Log in) con correo y contraseña.
- Como usuario, quiero cerrar sesión.
- Como usuario, quiero consultar, actualizar y eliminar mi cuenta.

### Administración
- Como administrador, quiero ver la lista de todos los usuarios.
- Como administrador, quiero actualizar los datos y el rol de un usuario.
- Como administrador, quiero eliminar a un usuario.

### Billeteras
- Como usuario, quiero crear varias billeteras, cada una con su nombre y su
  propia contraseña.
- Como usuario, quiero ver la lista de mis billeteras.
- Como usuario, quiero abrir una billetera con su contraseña para ver su saldo.

## Reglas
- Los colores de la página son **sky-blue** y **cloud-white**.
- Las contraseñas de usuario y de billetera se guardan solo como hash BCrypt.
- El correo es único y la contraseña tiene mínimo 8 caracteres.
- Un usuario solo puede ver, cambiar o borrar **sus propios** datos y billeteras.
- Al eliminar la cuenta se eliminan también sus billeteras.
- **Roles**: `USER` y `ADMIN`. Quien se registra con Sign up siempre es `USER`.
  El primer administrador se crea al arrancar el backend a partir de las
  variables `ADMIN_EMAIL` y `ADMIN_PASSWORD`; después un administrador puede
  dar o quitar el rol `ADMIN` a otros usuarios.
- El administrador ve nombre, correo, rol, fecha de alta y número de billeteras
  de cada usuario, pero **nunca** contraseñas, hashes ni saldos.
- Siempre debe quedar al menos un administrador: no se puede eliminar ni quitar
  el rol al último `ADMIN`.
- El saldo de una billetera nueva es 0. Depositar o retirar dinero queda para
  una spec posterior.

## Criterios de aceptación
### Frontend
- [ ] La navbar muestra "fintrack" a la izquierda y "Log in" y "Sign up" a la derecha.
- [ ] "Log in" y "Sign up" tienen texto sky-blue sobre una caja cloud-white y,
      al pasar el mouse, un efecto de ola en azul más claro (sin animación si el
      sistema pide reducir movimiento).
- [ ] `/signup` crea la cuenta y deja al usuario con la sesión iniciada.
- [ ] `/login` inicia sesión; con datos incorrectos muestra "Correo o contraseña incorrectos".
- [ ] Con sesión iniciada la navbar muestra el nombre del usuario y "Log out".
- [ ] `/wallets` (solo con sesión) lista las billeteras, permite crear una y
      abrirla con su contraseña para ver el saldo.
- [ ] `/account` (solo con sesión) permite ver, actualizar y eliminar la cuenta.
- [ ] Sin sesión, `/wallets` y `/account` redirigen a `/login`.
- [ ] El enlace "Admin" de la navbar y la página `/admin/users` solo aparecen
      para administradores; un `USER` que entra a `/admin/users` va a `/`.
- [ ] `/admin/users` lista los usuarios y permite cambiar su nombre, correo y
      rol, y eliminarlos.

### Backend
- [ ] `POST /api/auth/register` crea el usuario y devuelve un JWT; con un correo
      repetido responde 409.
- [ ] `POST /api/auth/login` devuelve un JWT; con datos incorrectos responde 401.
- [ ] `GET`, `PUT` y `DELETE /api/users/me` funcionan solo con un JWT válido.
- [ ] `POST` y `GET /api/wallets` crean y listan solo las billeteras del usuario.
- [ ] `POST /api/wallets/{id}/unlock` devuelve el saldo con la contraseña correcta,
      403 con una incorrecta y 404 si la billetera es de otro usuario.
- [ ] Al arrancar con `ADMIN_EMAIL` y `ADMIN_PASSWORD` y sin ningún
      administrador, se crea uno; si ya existe, no se hace nada.
- [ ] `GET /api/admin/users`, `PUT` y `DELETE /api/admin/users/{id}` responden
      403 a un `USER` y funcionan para un `ADMIN`, sin devolver hashes ni saldos.
- [ ] Eliminar o quitar el rol al último administrador responde 409.
- [ ] En MySQL las contraseñas aparecen solo como hash, nunca en texto plano.
- [ ] Backend y frontend tienen pruebas unitarias y pasan.

## Preguntas abiertas (a confirmar al revisar)
1. ~~"Consultar usuarios"~~ → Resuelto: se crea el rol `ADMIN`.
2. ~~Contraste~~ → Resuelto: el texto usa un sky-blue oscuro (#075985, contraste
   ≥ 5,6:1 también sobre la ola #BFE6F5); #87CEEB queda para la navbar y los bordes.
3. ~~Billeteras en esta spec~~ → Resuelto: crear, listar y abrir. Depositar y
   retirar dinero van en la spec 002.
