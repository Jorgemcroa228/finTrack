# 005 - Complete Body (completar FinTrack)

Plan: `plan.md`. Tasks: `tasks.md`.

## Objetivo
Terminar FinTrack como **sistema de gestión de gastos personales**: que cada
usuario registre sus ingresos y gastos por categoría, vea un dashboard con su
situación financiera, consulte a un asistente de IA (Gemini) sobre sus datos
reales y reciba correos de aviso, con todo desplegado en internet.

Se construye **sobre lo que ya existe** (specs 000–004): no se rehace el login,
el JWT, la navbar, el cielo ni la animación de la cartera. Lo nuevo se añade al
lado. Los pocos puntos en los que el enunciado del proyecto choca con lo ya
creado están en **Decisiones pendientes** y deben resolverse antes de programar.

## Módulos
Esta spec agrupa los módulos del enunciado. Cada uno se implementa y verifica
antes de pasar al siguiente.

| Módulo | Qué entrega |
|--------|-------------|
| M0 - Base técnica | Decisiones pendientes resueltas (PostgreSQL, Java 21) |
| M1 - Base de datos | Tablas `categories` y `transactions`, categorías predeterminadas |
| M2 - Autenticación | Lo existente + redirección al dashboard y aviso de registro |
| M3 - Movimientos | CRUD de ingresos y gastos (API y páginas) |
| M4 - Dashboard | Totales, balance, últimos movimientos y gráfica por categoría |
| M5 - Notificaciones | Cloudflare Worker + Resend: correo al registrarse y al crear un gasto |
| M6 - Agente IA | Asistente con Gemini y dos herramientas sobre datos reales |
| M7 - Despliegue | Railway (backend + BD), Vercel (frontend), Cloudflare (Worker) |

## Usuarios
- Rol **USER**: se registra, inicia sesión y administra **solo su propia**
  información financiera.
- Un usuario nunca puede ver, editar ni borrar movimientos de otro, ni a través
  de la API ni a través del agente de IA.

## Historias
### Autenticación (M2)
- Como visitante, quiero registrarme e iniciar sesión, y llegar a mi dashboard.
- Como usuario, quiero cerrar sesión.
- Como usuario, quiero recibir un correo de bienvenida al registrarme.

### Ingresos y gastos (M3)
- Como usuario, quiero registrar un ingreso o un gasto con descripción, valor,
  fecha y categoría.
- Como usuario, quiero ver mis ingresos y mis gastos en listas separadas,
  ordenadas por fecha (más recientes primero).
- Como usuario, quiero editar y eliminar un movimiento.
- Como usuario, quiero recibir un correo cuando registro un gasto nuevo.

### Dashboard (M4)
- Como usuario, al iniciar sesión quiero ver mi total de ingresos, total de
  gastos, balance disponible, mis últimos movimientos y una gráfica sencilla de
  gastos por categoría.

### Asistente IA (M6)
- Como usuario, quiero preguntar en lenguaje natural cosas como "¿Cuánto dinero
  tengo disponible?", "¿Cuánto he gastado este mes?", "¿En qué categoría gasto
  más dinero?" o "¿Cuáles son mis gastos de alimentación?" y recibir respuestas
  basadas en mis datos reales.

## Reglas
### Categorías (M1)
- Categorías predeterminadas, fijas (no hay pantalla para administrarlas):
  - **Ingresos (`INCOME`)**: Salario, Negocios, Otros ingresos.
  - **Gastos (`EXPENSE`)**: Alimentación, Transporte, Vivienda, Servicios,
    Entretenimiento, Salud, Otros gastos.

### Movimientos (M3)
- Tipo: `INCOME` o `EXPENSE`.
- Campos obligatorios: descripción (1–255 caracteres), valor (mayor que 0, con
  hasta 2 decimales, máximo 9.999.999.999.999,99), fecha y categoría.
- La categoría debe ser **del mismo tipo** que el movimiento (un gasto no puede
  ir en "Salario").
- La fecha no puede ser futura.
- Los valores se guardan como `DECIMAL(15,2)` y se manejan como `BigDecimal`
  (nunca `double`).
- Una sola moneda; los valores se muestran con formato de pesos (`$ 1.234,56`).
- Eliminar pide confirmación.

### Dashboard (M4)
- `Balance = Total de ingresos − Total de gastos`, calculado en el backend.
- Últimos movimientos: los 5 más recientes (ingresos y gastos juntos).
- Gráfica: total de gastos por categoría, de mayor a menor; solo categorías con
  gastos. Sin gastos se muestra un mensaje en lugar de la gráfica.
- Todo se calcula solo con los movimientos del usuario autenticado.

### Notificaciones (M5)
- Se envía un correo cuando un usuario **se registra** y cuando **registra un
  gasto nuevo** (no al editar ni para ingresos).
- El backend pide el envío al Worker; el Worker envía con Resend.
- Si el correo falla, el registro o el gasto **se guardan igual**; el fallo solo
  queda en el log.
- Solo el backend puede pedir envíos al Worker (secreto compartido).
- Claves de Resend y secretos solo en variables de entorno / secretos, nunca en
  el código.

### Agente IA (M6)
- Usa la API de Gemini con *function calling* y como mínimo dos herramientas:
  - **consultarBalance** (`getBalance`): total de ingresos, total de gastos y
    balance del usuario, opcionalmente en un rango de fechas.
  - **consultarGastosPorCategoria** (`getExpensesByCategory`): gastos del
    usuario agrupados por categoría, opcionalmente en un rango de fechas y
    filtrando una categoría (en ese caso incluye la lista de esos gastos).
- Las herramientas leen la base de datos real **del usuario autenticado**; el
  usuario sale del JWT, nunca de lo que diga el modelo ni el mensaje.
- El agente **no inventa** cifras: si no tiene datos, lo dice. No registra,
  edita ni elimina movimientos.
- La clave de Gemini solo vive en el backend; el frontend nunca la ve.
- Responde en español.

### Interfaz
- Pantallas: registro, inicio de sesión (specs 001/004), dashboard, ingresos,
  gastos y asistente IA.
- Diseño moderno, minimalista, con componentes reutilizables y adaptado a móvil.
- Sin animaciones complejas en las páginas nuevas.

### Despliegue (M7)
- Backend y la base de datos (MySQL) en **Railway**, frontend en **Vercel**, Worker en
  **Cloudflare**, desplegados con sus CLI (Railway CLI, Vercel CLI, Wrangler).
- Variables de entorno, CORS y credenciales configurados para producción.

### Fuera de alcance
Transferencias bancarias, bancos externos, presupuestos, deudas, varias
monedas, exportar a PDF/Excel, app móvil, que la IA modifique datos, y
cualquier función no escrita en esta spec.

## Criterios de aceptación
- [ ] Un usuario puede registrarse e iniciar sesión (como hoy) y acceder a su dashboard.
- [ ] Puede registrar, consultar, editar y eliminar ingresos y gastos.
- [ ] Un gasto con una categoría de ingreso (o al revés) se rechaza.
- [ ] La información se guarda en la base de datos (MySQL) y sigue ahí tras reiniciar.
- [ ] El dashboard muestra total de ingresos, total de gastos, balance, los 5
      últimos movimientos y la gráfica de gastos por categoría.
- [ ] Un usuario no puede ver ni modificar movimientos de otro (404).
- [ ] Al registrarse y al crear un gasto llega un correo enviado por el Worker.
- [ ] Si el Worker falla, el registro y el gasto se guardan igual.
- [ ] El agente responde las 4 preguntas de ejemplo usando sus herramientas y
      con cifras que coinciden con el dashboard.
- [ ] El agente no devuelve datos de otros usuarios ni modifica nada.
- [ ] Frontend, backend y Worker están desplegados y funcionan en producción.
- [ ] Backend, frontend y Worker tienen pruebas unitarias y pasan.

## Decisiones pendientes (resolver en T0 antes de programar)
El enunciado pide no cambiar nada de lo creado, pero algunos puntos chocan con
lo que ya existe. Cada uno tiene una opción recomendada.

> **Resuelto (usuario):** se **ajusta la base de datos que ya existe (MySQL)**
> añadiendo tablas, se reajusta el backend y **no se modifica lo ya hecho en el
> frontend** (solo se añaden páginas nuevas). Por tanto 1, 2 y 6 quedan así:
> MySQL, Java 17 y páginas nuevas con su propio diseño sin tocar la navbar,
> login ni el resto de páginas existentes.

1. ~~Base de datos — MySQL → PostgreSQL~~ → Resuelto: se mantiene **MySQL**.
   (Antes: **Base de datos — MySQL → PostgreSQL.**) Lo creado usa MySQL; el enunciado
   exige PostgreSQL (criterio "se almacena en PostgreSQL"). *Recomendado:*
   pasar a PostgreSQL. Implica cambiar el driver, las migraciones V1–V3 y el
   README, e instalar PostgreSQL en local. Los datos de prueba de MySQL no se
   migran.
2. ~~Java 17 → Java 21~~ → Resuelto: se mantiene Java 17 (JDK instalado).
   (Antes: **Java 17 → Java 21.**) El equipo tiene JDK 17 y el proyecto usa 17; el
   enunciado exige 21. *Recomendado:* instalar JDK 21 y subir `java.version`.
3. **Rol ADMIN y `/admin/users`.** El enunciado dice "un único rol, sin panel
   administrativo"; la spec 001 creó `ADMIN`. *Recomendado:* no tocarlo
   (cumple "no cambies nada"); el registro sigue creando siempre `USER`.
   Alternativa: retirarlo.
4. **Billeteras.** El enunciado no las menciona. *Recomendado:* dejarlas como
   están e independientes; los movimientos pertenecen al usuario, no a una
   billetera, y el balance del dashboard sale de los movimientos.
5. **Estructura de carpetas.** El enunciado propone `specs/000-setup …
   007-deployment` en la raíz; el proyecto usa `docs/specs/NNN-nombre`
   (AGENTS.md). *Recomendado:* mantener `docs/specs` y que esta spec cubra los
   módulos 001–007 del enunciado como M1–M7.
6. **Navegación en páginas privadas.** La navbar está oculta hasta bajar 300px
   y el cielo mide 1600px en todas las páginas (specs 002/003). *Recomendado:*
   las páginas privadas usan un diseño propio con su menú (Dashboard, Ingresos,
   Gastos, Asistente) colocado encima del cielo, sin cambiar la navbar.
7. **Correos con Resend.** Sin un dominio verificado, Resend solo deja enviar
   al correo del dueño de la cuenta. ¿Tienes un dominio para verificar? Si no,
   en pruebas los correos solo llegarán a tu propio correo.
8. **Cuentas de despliegue.** Hacen falta cuentas en Railway, Vercel,
   Cloudflare, Resend y una clave de Gemini (Google AI Studio). Los despliegues
   los haces tú o los hago yo con tus CLI ya autenticadas; no se despliega nada
   sin tu confirmación.
9. **Dependencias nuevas** (AGENTS.md exige preguntar): ver la tabla en
   `plan.md` → "Dependencias nuevas".
10. **Spec 004** (rediseño de Log in / Sign up) sigue sin aprobar. ¿Se hace
    antes, después o se descarta?
