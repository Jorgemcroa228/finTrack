# Plan 006 - Change Styles

Spec: `spec.md`. Tasks: `tasks.md`.

Solo cambia el frontend. **No se agregan dependencias npm**: la fuente se carga
con un `<link>` a Google Fonts y el vidrio es CSS. Este plan sigue las opciones
por defecto de las preguntas abiertas de `spec.md` (fondo y ola solo en
`/login` y `/signup`, Bebas Neue en toda la web, Google Fonts).

## Archivos que cambian
| Archivo | Cambio |
|---------|--------|
| `frontend/public/auth-bg.webp` | Nuevo: "Red azul abstracta sobre fondo blanco" optimizada |
| `frontend/src/index.html` | `preconnect` y `<link>` de Google Fonts (Bebas Neue, `display=swap`) |
| `frontend/src/styles.css` | Variables nuevas, fuente global, clases `.auth-page`, `.liquid-glass`, `.wave-fill-btn` |
| `frontend/src/app/pages/login/login.page.html` / `.ts` | Clases nuevas; clase de fondo en `<body>` |
| `frontend/src/app/pages/signup/signup.page.html` / `.ts` | Igual que login |
| `frontend/src/app/shared/auth-background.ts` | Nuevo: helper que pone/quita la clase de fondo en `<body>` |
| `login.page.spec.ts`, `signup.page.spec.ts`, `auth-background.spec.ts` | Pruebas nuevas |

## Imagen de fondo
- Origen: `C:\Users\jorge\Downloads\Red azul abstracta sobre fondo blanco.webp`
  (1661×947, 1,6 MB).
- Se recomprimió una vez (fuera de la app) a WebP calidad 75, 1661×947 → **230 KB**
  → objetivo < 300 KB, y se guarda como `frontend/public/auth-bg.webp`
  (nombre sin espacios ni tildes para la URL).
- CSS:
  ```css
  body.has-auth-bg {
    background: var(--cloud-white) url('/auth-bg.webp') center / cover no-repeat fixed;
  }
  ```
- **Solo en `/login` y `/signup`**: la imagen es del `body`, que está fuera de
  los componentes. Un helper `useAuthBackground()` (en `shared/auth-background.ts`)
  usa `inject(DOCUMENT)` + `Renderer2` para añadir `has-auth-bg` al `<body>` al
  crear la página y `DestroyRef.onDestroy` para quitarla al salir. Lo llaman los
  constructores de `LoginPage` y `SignupPage`.
- En móvil, `background-attachment: fixed` se ignora en algunos navegadores; se
  acepta (la imagen hace scroll con la página).

## Tarjeta *liquid glass* azul (`.liquid-glass`)
Las plantillas cambian `class="card form"` por `class="liquid-glass form"`.
```css
.liquid-glass {
  position: relative;
  isolation: isolate;
  border-radius: 28px;
  padding: 2rem;
  background: linear-gradient(135deg, rgba(0, 0, 214, 0.22), rgba(56, 132, 255, 0.12));
  backdrop-filter: blur(18px) saturate(180%);
  border: 1px solid rgba(255, 255, 255, 0.55);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.85),   /* brillo superior */
    inset 0 -12px 24px rgba(0, 0, 214, 0.12),   /* profundidad del líquido */
    0 24px 60px -20px rgba(0, 0, 160, 0.45);    /* sombra azul */
}
/* Reflejo curvo: luz sobre la superficie del vidrio. */
.liquid-glass::before {
  content: '';
  position: absolute;
  inset: 0;
  z-index: -1;
  border-radius: inherit;
  background: radial-gradient(120% 60% at 20% 0%, rgba(255, 255, 255, 0.55), transparent 60%);
  pointer-events: none;
}
```
- Texto dentro: `color: #0b1b5c` (azul muy oscuro) y etiquetas con algo más de
  peso; el contraste se verifica sobre la zona más clara y la más oscura del
  vidrio con el fondo detrás (manual, con DevTools).
- Campos: fondo `rgba(255, 255, 255, 0.85)`, borde `rgba(0, 0, 214, 0.25)`,
  foco `0 0 0 4px rgba(0, 0, 214, 0.25)`.
- `@media (prefers-reduced-transparency: reduce)` y
  `@media (prefers-contrast: more)`: fondo `#eef2ff` sólido, sin `backdrop-filter`,
  borde `#0000d6`.
- Navegadores sin `backdrop-filter`: `@supports not (backdrop-filter: blur(1px))`
  → fondo `rgba(238, 242, 255, 0.95)`.

## Botón con relleno `#0000d6` (`.wave-fill-btn`) y resto de botones (`.wave-btn`)
La primera versión usaba una ola (agua que sube + cresta ondulada que rueda).
**Al usuario no le gustó**, así que se reemplazó por un **barrido** horizontal,
en los dos tipos de botón. Los nombres de clase se mantienen para no tocar las
plantillas que los usan.
- `::before` cubre todo el botón (`inset: 0`) con el color de relleno y empieza
  en `transform: scaleX(0)` con `transform-origin: right`.
- `:hover:not(:disabled)` / `:focus-visible`: `scaleX(1)` con
  `transform-origin: left` → el color **entra por la izquierda**; al salir
  vuelve a `scaleX(0)` con origen a la derecha → **sale por la derecha**.
- `transition: transform 400ms cubic-bezier(0.25, 1, 0.5, 1)`: solo anima
  `transform` (lo hace la GPU) y se puede interrumpir a mitad sin saltos.
- Sin `::after` ni la animación `wave-roll` (eliminada de `styles.css`).
- `.wave-fill-btn` (Log in / Sign up): relleno `--wave-blue` (`#0000d6`) y texto
  blanco al hover/focus.
- `.wave-btn` (resto de la web): relleno `--sky-blue-light`, el texto sigue en
  `--sky-blue-text`.
- `:active`: `transform: scale(0.97)` (respuesta al presionar).
- `:disabled`: sin relleno, opacidad 0,6.
- `@media (prefers-reduced-motion: reduce)`: sin transiciones (el color cambia
  al instante).
- Variable `--wave-blue: #0000d6`.

## Navbar visible en `/login` y `/signup`
- `navbar.ts`: constante `ALWAYS_VISIBLE_PATHS = ['/login', '/signup']`; la
  ruta actual sale de `router.events` (`NavigationEnd`) con `toSignal`, y
  `visible = computed(() => scrolled() || ALWAYS_VISIBLE_PATHS.includes(path()))`.
  En esas páginas además desaparece `inert` (se puede usar con teclado).
- `styles.css`: `body.has-auth-bg .page { margin-top: 6rem }` para que la navbar
  fija no tape el formulario.

## Formulario a la derecha, azul oscuro transparente y botones centrados
- `body.has-auth-bg .page`: `max-width: 28rem` y
  `margin: 6rem clamp(1rem, 6vw, 6rem) 2rem auto` → pegado a la derecha.
- `.liquid-glass`: fondo `rgba(12, 74, 110, 0.74)` = color del footer
  (`--sky-blue-dark`) transparente (0,74 es el mínimo para que el texto blanco
  tenga ≥ 4,5:1 sobre la zona blanca de la imagen: 4,71) y sombra **pequeña y
  profunda** `0 6px 14px -2px rgba(4, 30, 46, 0.85)` (tono más oscuro del color
  del footer, pegada a la caja),
  `backdrop-filter: blur(16px) saturate(160%)`, texto blanco, borde
  `rgba(255, 255, 255, 0.28)` y reflejo más suave.
  - Campos: fondo `rgba(255, 255, 255, 0.92)`, texto `#0b1b5c`; foco con anillo celeste.
  - Errores: `#fecaca` (rojo claro) sobre el azul oscuro.
  - "¿No tienes cuenta?": `#dbeafe`, centrado; enlace blanco.
  - Sin transparencia / alto contraste: `--sky-blue-dark` sólido con borde blanco.
- `.wave-fill-btn`: `justify-self: center` (antes `start`).

## Botones más pequeños y cuadrados
- `.wave-fill-btn`: `padding: 0.4rem 1rem`, `font-size: 1rem`,
  `border-radius: 10px` (antes píldora `999px`) y `justify-self: start` para
  que no se estire a todo el ancho del formulario.

## Fuente Bebas Neue
- `index.html`:
  ```html
  <link rel="preconnect" href="https://fonts.googleapis.com" />
  <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin />
  <link href="https://fonts.googleapis.com/css2?family=Bebas+Neue&display=swap" rel="stylesheet" />
  ```
- `styles.css`: `--font-brand: 'Bebas Neue', system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif;`
  y `body { font-family: var(--font-brand); letter-spacing: 0.02em; }`.
- Bebas Neue tiene un solo peso (400): los `font-weight: 600/700/800` actuales
  se verán igual (el navegador no inventa negrita si se pone
  `font-synthesis: none`). La jerarquía se mantiene con tamaño y color.
- Legibilidad (todo en mayúsculas):
  - `font-size` base 1.1rem y `line-height: 1.35`;
  - `input, select, textarea, button { font-family: inherit }` (los controles no
    heredan la fuente por defecto);
  - cifras con `font-variant-numeric: tabular-nums` donde ya existe.
- El `system-ui` de `body` en `styles.css` se reemplaza por la variable.

## Pruebas
### Unitarias (`ng test`, Vitest + jsdom)
jsdom no calcula estilos, desenfoques, animaciones ni fuentes: las pruebas
comprueban clases, atributos y comportamiento; lo visual va a la verificación
manual.
- `auth-background.spec.ts`: al crear una página que usa el helper, `<body>`
  tiene `has-auth-bg`; al destruirla, ya no.
- `login.page.spec.ts` (además de las 3 existentes, que siguen pasando):
  - el formulario tiene la clase `liquid-glass`;
  - el botón de enviar tiene `wave-fill-btn`;
  - `<body>` tiene `has-auth-bg` mientras la página está abierta y la pierde al destruirla.
- `signup.page.spec.ts`: lo mismo para Sign up.
- `app.spec.ts` / `home.page.spec.ts`: `<body>` no tiene `has-auth-bg` fuera de
  login y signup.
- Todas las pruebas existentes siguen pasando (no cambia el comportamiento).

### Navbar
- `navbar.spec.ts`: con scroll 0, en `/login` y `/signup` la navbar es visible
  (sin `inert`); al ir a `/wallets` vuelve a estar oculta.

### Verificación manual (navegador)
- `/login` y `/signup`: red azul de fondo en toda la ventana; vidrio azul con
  el fondo desenfocado, borde claro y brillo arriba.
- Ir a `/` o `/wallets`: el fondo de red ya no está.
- Hover y Tab sobre el botón: el barrido `#0000d6` lo llena entero de
  izquierda a derecha y el texto es blanco; al salir, sale por la derecha.
  Pasar el mouse de entrada y salida rápido: no salta.
- Botones de otras páginas (billeteras, cuenta, ingresos…): mismo barrido en
  celeste, sin ola.
- "Reducir movimiento" activado: solo cambio de color.
- "Efectos de transparencia" desactivado en Windows: tarjeta sólida.
- Toda la web en Bebas Neue (DevTools → Computed → Rendered Fonts). Con la red
  bloqueada a `fonts.googleapis.com` se ve la fuente del sistema.
- Contraste del texto de la tarjeta ≥ 4,5:1 (DevTools → selector de color).
  Con la tarjeta "clay" (T11), medido sobre los píxeles reales: pista de abajo
  5,2:1, errores 5,7–6,5:1.
- Peso de `auth-bg.webp` < 300 KB (pestaña Red).

## Cambio: tarjeta "clay" (T11, 2026-12-08)
- `styles.css`: la clase `.liquid-glass` (y su reflejo `::before`, el
  `backdrop-filter` y las reglas de transparencia reducida) se sustituye por
  `.clay-card`: `border-radius: 50px`, degradado `#e0f4fc` → `--sky-blue-light`
  → `--sky-blue`, tres sombras internas abajo y cinco externas en capas en
  `rgba(12, 74, 110, …)`, texto `--sky-blue-dark`, errores `#991b1b`.
  Atribución "Uiverse.io by adamgiebl" en el comentario.
- `login.page.html` / `signup.page.html`: `class="clay-card form"`.
- Pruebas: `login.page.spec.ts` y `signup.page.spec.ts` comprueban `clay-card`.

## Cambio: botón "neumorphism" (T12, 2026-12-08)
- `styles.css`: `.wave-fill-btn` (barrido `#0000d6`) se sustituye por `.neu-btn`:
  fondo y borde `--sky-blue-light`, `border-radius: 0.5em`, `padding: 0.55em
  1.6em`, `box-shadow: 6px 6px 12px #8fb9ca, -6px -6px 12px #effaff`; hover con
  borde blanco; `:active` con sombras de 4 px; transición de 0,3 s (sin ella con
  movimiento reducido). Atribución "Uiverse.io by adamgiebl" en el comentario.
- `login.page.html` / `signup.page.html`: `class="neu-btn"`.
- Pruebas: `login.page.spec.ts` y `signup.page.spec.ts` comprueban `neu-btn`.

## Cambio: botón Log out (T13, 2026-12-08)
- `navbar.html`: Log out pasa de `.wave-btn` (compartida con unos 12 botones)
  a una clase propia, `.logout-btn`, definida en `navbar.css`.
- `.logout-btn`: `border-radius: 10px`, `padding: 0.4rem 1rem`, borde y texto
  `--sky-blue-dark` (color del footer), fondo `--cloud-white`; la ola también
  es `--sky-blue-dark`.
- La ola es `::before`: una mancha de bordes ondulados (`border-radius: 42% 45%
  40% 47%`, 260 % del ancho) centrada en la esquina inferior derecha, en
  `scale(0)`; en hover pasa a `scale(1) rotate(160deg)` en 650 ms
  (`cubic-bezier(0.45, 0, 0.25, 1)`), así crece girando en diagonal hasta la
  esquina superior izquierda. El texto cambia a blanco con 200 ms de retraso
  para no perderse sobre el fondo claro.
- Pruebas: `navbar.spec.ts` comprueba `button.logout-btn`. Revisado en Edge
  sin interfaz con capturas a 0, 120, 250, 330 y 900 ms del hover.
