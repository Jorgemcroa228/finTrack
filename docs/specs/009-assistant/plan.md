# Plan 009 - Assistant

Spec: `spec.md`. Tasks: `tasks.md`.

## Resumen
1. Nuevo componente `AssistantFab` (botón fijo del asistente) en `app.html`,
   junto al navbar y el footer, para que esté en todas las páginas.
2. `/assistant` entra en las rutas con navbar visible desde arriba.
3. `AppShell` deja sitio arriba al navbar solo en `/assistant`.

Sin dependencias nuevas. Solo frontend.

## Archivos
| Archivo | Cambio |
|---------|--------|
| `frontend/src/app/layout/assistant-fab/assistant-fab.ts` | Nuevo. Componente standalone, sin lógica (se ve siempre) |
| `frontend/src/app/layout/assistant-fab/assistant-fab.html` | Nuevo. `<a routerLink="/assistant">` con el loader dentro |
| `frontend/src/app/layout/assistant-fab/assistant-fab.css` | Nuevo. Posición fija, 90 × 90 px, loader de Nawsome adaptado |
| `frontend/src/app/layout/assistant-fab/assistant-fab.spec.ts` | Nuevo. Pruebas |
| `frontend/src/app/app.ts` / `app.html` | Importar y colocar `<app-assistant-fab />` |
| `frontend/src/app/layout/navbar/navbar.ts` | Añadir `'/assistant'` a `ALWAYS_VISIBLE_PATHS` |
| `frontend/src/app/layout/navbar/navbar.spec.ts` | Prueba: visible arriba en `/assistant` |
| `frontend/src/app/layout/app-shell/app-shell.ts` / `.html` / `.css` | Clase `has-navbar` en `/assistant`: espacio arriba y menú lateral debajo del navbar |
| `frontend/src/app/layout/app-shell/app-shell.spec.ts` | Prueba: `has-navbar` solo en `/assistant` |

## Diseño
### Ruta actual
Igual que el navbar: una señal `path` a partir de `NavigationEnd` del router
(`toSignal`), sin query ni hash. Para no repetir código, se extrae una función
`currentPathSignal()` en `frontend/src/app/core/routing/current-path.ts`, que
usan el navbar y `AppShell`. El botón no la necesita: se ve en todas las
páginas.

### Botón (`AssistantFab`)
```html
<a routerLink="/assistant" class="assistant-fab" aria-label="Abrir el asistente">
  <span class="spinner" aria-hidden="true"></span>
</a>
```
- `.assistant-fab`: `position: fixed; right: 1.5rem; bottom: 1.5rem;
  width: 90px; height: 90px;` **sin fondo ni sombra** (`background:
  transparent`); `border-radius: 50%` solo para la forma del contorno de foco;
  `display: grid; place-items: center; z-index: 110` (el navbar usa 100).
- Hover: escala ligera (1.05) en 150 ms; `:focus-visible` con contorno azul.
- `.spinner`: el CSS de `Nawsome_purple-mule-73` con estos ajustes:
  - `font-size` del contenedor para que las formas (10em) midan unos 70 px y
    quepan girando dentro de los 90 px.
  - Las animaciones se renombran (`assistant-fab-spin-before/after`) para no
    chocar con otras.
  - Se conserva el comentario de atribución "From Uiverse.io by Nawsome".
- `@media (prefers-reduced-motion: reduce)`: `animation: none`.
- `@media (max-width: 720px)`: `bottom: 5.5rem` para quedar sobre el menú
  inferior de `AppShell`; `right: 1rem`.

### Navbar en `/assistant` y `/account`
- `ALWAYS_VISIBLE_PATHS = ['/login', '/signup', '/assistant', '/account']`.
- `/account` no usa `AppShell`: su `<main class="page">` lleva además la clase
  `has-navbar`, y `styles.css` le da `margin-top: 6rem` (8rem en ≤ 560 px).
- `AppShell`: `hasNavbar = computed(() => path() === '/assistant')`;
  `[class.has-navbar]` en `.shell`.
  - `.shell.has-navbar { padding-top: 6rem; }`
  - `.shell.has-navbar .menu { top: 6rem; }` (el menú lateral es `sticky`).
  - `@media (max-width: 560px)`: `padding-top: 8rem`, porque el navbar ocupa
    dos líneas (104 px). Añadido tras la revisión en navegador.

## Pruebas
Unitarias (Vitest + jsdom, `ng test`):
- `assistant-fab.spec.ts`
  - Muestra un enlace con `aria-label="Abrir el asistente"` y
    `href="/assistant"`.
  - La animación está marcada `aria-hidden="true"`.
  - Sigue visible después de navegar a `/assistant`.
  - Pulsar el enlace navega a `/assistant`.
- `navbar.spec.ts`: en `/assistant` el navbar tiene `is-visible` con
  `scrollY = 0`; en `/wallets` sigue oculto arriba (sin regresión).
- `app-shell.spec.ts`: `has-navbar` en `/assistant` y no en `/dashboard`.
- `navbar.spec.ts`: también visible arriba en `/account`.
- `account.page.spec.ts`: el `<main>` lleva `has-navbar`.
- `app.spec.ts`: la app renderiza `app-assistant-fab`.
- Suite completa en verde (116 pruebas actuales + nuevas).

Manual (navegador):
- Ver el botón y su giro en `/`, `/login`, `/wallets`, `/dashboard` y
  `/assistant`.
- Scroll: el botón queda fijo. Clic y Enter abren `/assistant`; sin sesión,
  `/login`.
- `/assistant`: navbar arriba sin tapar el contenido.
- Móvil (DevTools, 390 px): el botón no tapa el menú inferior.
- Windows "efectos de animación" desactivado: la forma no gira.

## Riesgos
- **Rendimiento:** dos pseudo-elementos girando en 3D; solo `transform`, que
  el navegador compone en la GPU. Bajo impacto.
- **Contraste sin fondo:** la forma es negra; sobre el footer azul oscuro o
  la red azul de login/signup se verá menos. Revisar en la prueba manual; si
  no se distingue, se puede aclarar el color en esas zonas (requiere nueva
  aprobación).
- **Tapa contenido:** el botón puede cubrir algo en la esquina (p. ej. el
  final del footer). Se deja margen; revisar en la prueba manual.
- **Licencia:** los componentes de uiverse.io son MIT; se mantiene la
  atribución en el CSS.

## Cambio: navbar en todas las páginas menos la principal (T10, 2026-12-08)
- `navbar.ts`: se eliminan `SHOW_AFTER_PX` (300) y `ALWAYS_VISIBLE_PATHS`;
  `visible = path !== '/' || scrollY >= HOME_SHOW_AFTER_PX (1100)`.
- `styles.css`: `.page` pasa a `margin: 6rem auto 2.5rem` (8rem arriba en
  ≤ 560 px). Se elimina `.page.has-navbar` y la clase en `account.page.html`.
- `app-shell`: `.shell` con `padding-top: 6rem` siempre (8rem en ≤ 560 px) y
  el menú lateral `sticky` con `top: 6rem` en escritorio. Se eliminan
  `NAVBAR_PATHS`, `hasNavbar` y la clase `has-navbar`.
- Pruebas: `navbar.spec.ts` reescrito (inicio: oculto arriba, aparece a
  1100 px, se oculta al subir, visible si carga con scroll; resto de páginas:
  visible arriba y al hacer scroll; al volver al inicio se oculta). Se quitan
  las pruebas de `has-navbar` de `app-shell.spec.ts` y `account.page.spec.ts`.
