# Plan 002 - Update

Spec: `spec.md`. Tasks: `tasks.md`.

Solo cambia el frontend (`frontend/`). No hay migraciones, endpoints ni cambios
en el backend. **No se agregan dependencias**: todo es CSS y Angular (signals);
GSAP no hace falta.

## Archivos que cambian
| Archivo | Cambio |
|---------|--------|
| `frontend/public/sky.jpg` | Imagen nueva (la aporta el usuario) |
| `frontend/src/styles.css` | Variables nuevas, clase `.sky-btn`, clase `.sky-hero` |
| `frontend/src/app/pages/home/home.page.html` | Banda `.sky-hero` arriba de la página de inicio (solo en `/`) |
| `frontend/src/app/layout/navbar/navbar.ts` | Signal `visible` según el scroll |
| `frontend/src/app/layout/navbar/navbar.html` | Clase `is-visible`, `inert` y `.sky-btn` en "Log in" / "Sign up" |
| `frontend/src/app/layout/navbar/navbar.css` | Navbar fija, oculta por defecto, fondo blanco transparente |

## Navbar (`layout/navbar`)
### Comportamiento
- Constante `SHOW_AFTER_PX = 300`.
- Signal `visible = signal(false)`; se actualiza con `window.scrollY >= 300`.
- Se escucha el evento `scroll` de `window` con
  `host: { '(window:scroll)': 'onScroll()' }` en el `@Component` (sin
  `@HostListener`, sin RxJS extra). `onScroll()` solo hace `visible.set(...)`;
  el signal no cambia si el valor es el mismo, así que no hay trabajo de más en
  cada píxel.
- Al crearse llama a `onScroll()` una vez, por si la página ya carga con scroll
  (por ejemplo al recargar a mitad de página).

### Plantilla
- `<header class="navbar" [class.is-visible]="visible()" [attr.inert]="visible() ? null : ''">`.
  - `inert` cuando está oculta: no recibe clics ni foco de teclado y los
    lectores de pantalla la ignoran (regla "no se puede pulsar").
- "Log in" y "Sign up" pasan de `wave-btn` a `sky-btn`. "Log out" se queda con
  `wave-btn`.

### Estilos (`navbar.css`)
```css
.navbar {
  position: fixed;
  inset: 0 0 auto 0;          /* arriba, todo el ancho */
  z-index: 100;
  opacity: 0;
  background: var(--cloud-white-glass);
  backdrop-filter: blur(8px);
  transition: opacity 200ms ease-out;
}
.navbar.is-visible { opacity: 1; }

@media (prefers-reduced-motion: reduce) {
  .navbar { transition: none; }
}
```
- Al ser `fixed`, la navbar ya no ocupa espacio: el contenido empieza arriba,
  sobre la imagen.
- Los textos de la navbar (`.brand`, `.nav-link`, `.user-name`) siguen en
  `--sky-blue-dark`, que se lee bien sobre blanco transparente.

## Botones "Log in" y "Sign up" (`.sky-btn` en `styles.css`)
- Clase global nueva `.sky-btn` que reproduce el botón "Hover me" de
  joe-watson-sbf (estructura, bordes, sombras y animación de hover), cambiando
  el amarillo por la paleta azul:
  - línea y relleno → `--sky-blue` (`#87CEEB`) en vez de `#ffc506`;
  - texto en reposo → `--sky-blue-text` (`#075985`);
  - texto en hover → `--sky-blue-dark` (`#0C4A6E`, contraste ≈ 5,4:1 sobre
    `#87CEEB`).
- Foco visible igual que en la spec 001: `outline: 3px solid var(--sky-blue-dark)`.
- `@media (prefers-reduced-motion: reduce)`: sin `transition` ni `animation`;
  solo cambia el color de fondo en hover/focus.
- `.wave-btn` no se toca: lo siguen usando "Log out" y los formularios.
- Origen: "Hover me" de joe-watson-sbf (`swift-husky-44`, repositorio público
  `uiverse-io/galaxy`, licencia MIT). Fondo transparente; al hover/focus:
  1. `::before` (línea de 2px abajo) crece de 0 a 100% de ancho en 0,5s;
  2. `::after` (relleno, `z-index: -1`) sube de 0 a 100% de alto con 0,4s de
     retraso;
  3. el texto pasa a `--sky-blue-dark` con 0,5s de retraso.
  `isolation: isolate` en el botón para que el relleno no quede detrás de la
  navbar. No necesita elementos extra en el HTML.

## Imagen de fondo (`.sky-hero`)
- `sky.jpg` va en `frontend/public/`, así que se sirve en `/sky.jpg`.
- Solo en la página de inicio: al principio de `home.page.html` (antes estaba en
  `app.html` para todas las páginas; se movió a petición del usuario):
  ```html
  <app-navbar />
  <div class="sky-hero" data-testid="sky-hero" aria-hidden="true"></div>
  <router-outlet />
  ```
- En `styles.css`:
  ```css
  .sky-hero {
    height: 1600px;
    background: var(--sky-blue) url('/sky.jpg') center / cover no-repeat;
  }
  ```
  - `--sky-blue` de fondo por si la imagen tarda o no carga.
  - Es decorativa (`aria-hidden`), por eso va como fondo CSS y no como `<img>`.
- Va **solo en la página de inicio** (pregunta abierta 3 resuelta).

## Variables CSS nuevas (`styles.css`)
| Variable | Valor | Uso |
|----------|-------|-----|
| `--cloud-white-glass` | `rgba(248, 250, 252, 0.75)` | Fondo de la navbar visible (cloud-white transparente) |

## Pruebas
### Unitarias (`ng test`, Vitest + jsdom)
En jsdom no hay scroll real: las pruebas fijan `window.scrollY` con
`Object.defineProperty(window, 'scrollY', { value: N, configurable: true })` y
lanzan `window.dispatchEvent(new Event('scroll'))`. Se restaura en `afterEach`.

- `navbar.spec.ts` (nuevas):
  - al cargar con `scrollY = 0` la navbar no tiene `is-visible` y tiene `inert`;
  - con `scrollY = 299` sigue oculta;
  - con `scrollY = 300` tiene `is-visible` y no tiene `inert`;
  - al volver de 400 a 100 se oculta otra vez;
  - si la página carga ya con `scrollY = 500`, empieza visible;
  - sin sesión, "Log in" y "Sign up" tienen la clase `sky-btn` (y no `wave-btn`);
  - con sesión, "Log out" sigue con `wave-btn`.
- `navbar.spec.ts` (existentes): siguen pasando (textos, sesión, admin, logout).
- `home.page.spec.ts`: la página de inicio muestra la banda `[data-testid="sky-hero"]`;
  `app.spec.ts`: el shell ya no la tiene.

jsdom no calcula estilos reales (opacidad, imagen, animaciones); eso se
comprueba en la verificación manual.

### Verificación manual (navegador)
- Al cargar, la navbar no se ve; al bajar 300px aparece con fondo blanco
  transparente; al subir se oculta.
- Con la navbar oculta, Tab no llega a sus enlaces.
- "Log in" y "Sign up" se ven como el botón "Hover me" en azul claro, con su
  efecto al pasar el mouse.
- Con "reducir movimiento" del sistema activado, los botones no se animan.
- `sky.jpg` se ve arriba con 1600px de alto y cubre todo el ancho.
- En `/login` y `/signup` se comprueba qué pasa con la navbar en una página
  corta (pregunta abierta 1).
