# 009 - Assistant (acceso directo al asistente)

Plan: `plan.md`. Tasks: `tasks.md`.

## Objetivo
Que el asistente con IA (spec 005) esté a un clic desde cualquier página,
con un botón fijo en la esquina inferior derecha, y que la página del
asistente muestre el navbar de la web.

Es un cambio solo de frontend. No cambia el backend ni el agente.

## Alcance
| Incluye | No incluye |
|---------|------------|
| Botón del asistente (90 × 90 px) abajo a la derecha en todas las páginas | Cambiar el agente, sus herramientas o la página de chat |
| Animación del botón: loader de uiverse.io de Nawsome | Abrir el chat en una ventana flotante sobre la página |
| El botón lleva a `/assistant` | Nuevas dependencias |
| Navbar visible desde arriba en `/assistant` y `/account` | Cambiar el navbar en las demás páginas |

## Historias
- Como usuario, desde cualquier página quiero un botón siempre visible que me
  lleve al asistente, para preguntarle por mis finanzas sin buscar el menú.
- Como usuario, en la página del asistente quiero ver el navbar de la web,
  para moverme al resto de páginas o cerrar sesión desde ahí.

## Reglas
### Botón del asistente
- Es un `div` de **90 × 90 px** en la parte **derecha y abajo** de la pantalla.
- **Posición fija** (`position: fixed`): se queda en la esquina aunque se
  haga scroll. (Se pidió "estática"; con `position: static` CSS no permite
  colocarlo en una esquina. El usuario confirmó `fixed`.)
- **Imagen:** el loader de Nawsome en uiverse.io con 6,2 mil vistas y 586
  guardados (`Nawsome_purple-mule-73` en el repositorio
  `uiverse-io/galaxy`): una forma negra que gira en 3D. Es CSS puro con un SVG
  incrustado, sin imágenes externas ni librerías. Se escala para caber en el
  botón.
- **Sin fondo:** solo se ve la forma negra girando. El área de clic sigue
  siendo de 90 × 90 px aunque sea transparente.
- **Al hacer clic** lleva a `/assistant`. Es un enlace (`<a>`) para que funcione
  con teclado, clic central y lectores de pantalla.
- **Accesibilidad:** nombre accesible "Abrir el asistente"; la animación es
  decorativa (`aria-hidden`); foco visible con teclado.
- **Movimiento reducido:** con `prefers-reduced-motion` la forma no gira.
- **Encima de todo:** queda por encima del contenido y del footer
  (`z-index` mayor que el del navbar), sin tapar el navbar.
- **También se muestra en `/assistant`** (decisión del usuario), aunque ahí
  lleve a la misma página.
- **Sin sesión:** se muestra igual. Al pulsarlo, la guarda de autenticación
  lleva a `/login`, como cualquier página privada.
- **Móvil (≤ 720 px):** en las páginas de finanzas hay un menú fijo abajo
  (spec 005); el botón sube por encima de él para no taparlo.

### Navbar en `/assistant`
- En `/assistant` el navbar se ve **desde arriba**, sin esperar al scroll (como
  en login y signup, spec 006).
- El contenido del asistente y su menú lateral bajan lo necesario para que el
  navbar no los tape.
- Las demás páginas de finanzas (dashboard, ingresos, gastos) no cambian.

### Navbar en `/account` (cambio pedido el 2026-12-08)
- En `/account` (Mi cuenta) el navbar también se ve **desde arriba**.
- El contenido baja para que el navbar no tape el título "Mi cuenta".

## Criterios de aceptación
1. En todas las páginas (`/`, `/login`, `/wallets`, `/dashboard`,
   `/assistant`…) hay un botón de 90 × 90 px abajo a la derecha, sin fondo, con
   la forma negra girando.
2. El botón sigue en la esquina al hacer scroll.
3. Al pulsarlo (o con Enter) se abre `/assistant`; sin sesión, `/login`.
4. En `/assistant` el navbar se ve desde arriba, sin tapar el título, el chat
   ni el menú lateral. En `/account` también, sin tapar "Mi cuenta".
5. Con "reducir movimiento" activado la forma queda quieta.
6. En móvil el botón no tapa el menú inferior de las páginas de finanzas.
7. Pruebas unitarias en verde (`ng test`).

## Decisiones (preguntas resueltas, 2026-12-08)
1. **Posición:** `fixed`.
2. **Fondo:** sin fondo, solo la forma negra.
3. **En `/assistant`:** el botón también se muestra.
4. **Sin sesión:** se muestra y al pulsarlo lleva al login.

## Cambio: navbar desde el inicio en todas las páginas menos la principal (2026-12-08)
A pedido del usuario, la regla del navbar se simplifica:
- **Página principal (`/`):** sin cambios. El navbar aparece al bajar 1100 px.
- **Todas las demás páginas** (login, signup, billeteras, cuenta, admin,
  dashboard, ingresos, gastos, asistente): el navbar se ve **desde arriba**.
  Ya no existe la espera de 300 px de la spec 002.
- En todas esas páginas el contenido baja para que el navbar fijo no tape el
  título (6rem; 8rem en pantallas de 560 px o menos, donde el navbar ocupa dos
  líneas).
- Reemplaza las reglas anteriores de esta spec sobre `/assistant` y
  `/account`, que quedan incluidas.
