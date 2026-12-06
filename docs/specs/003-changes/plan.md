# Plan 003 - Changes

Spec: `spec.md`. Tasks: `tasks.md`.

Solo cambia el frontend (`frontend/`). No hay migraciones, endpoints ni cambios
en el backend. **No se agregan dependencias**: la animación usa `<canvas>` y la
API del navegador; GSAP no hace falta.

## Archivos que cambian
| Archivo | Cambio |
|---------|--------|
| `frontend/public/scroll/frame-0001.webp` … `frame-0190.webp` | Fotogramas de `Documents/SCROLL` sin el fondo verde (WebP transparente) |
| `frontend/src/styles.css` | Variables `--hover-blue` y `--sky-hero-height: 1600px`; colores de hover de `.sky-btn`; `.sky-hero` usa `--sky-hero-height` |
| `frontend/src/app/layout/navbar/navbar.css` | `box-shadow` inferior |
| `frontend/src/app/pages/home/scroll-sequence/scroll-sequence.ts` (+ `.html`, `.css`, `.spec.ts`) | Componente nuevo de la animación |
| `frontend/src/app/pages/home/scroll-sequence/frames.ts` (+ `.spec.ts`) | Funciones puras: ruta y número de fotograma |
| `frontend/src/app/pages/home/home.page.ts` / `.html` | Incluye `<app-scroll-sequence />` |

## Navbar
### Hover de "Log in" y "Sign up" (`.sky-btn` en `styles.css`)
- Variable nueva `--hover-blue: #0000ff`.
- `::before` (línea) y `::after` (relleno) pasan de `--sky-blue` a
  `--hover-blue`.
- `:hover` / `:focus-visible`: `color: #fff` (en vez de `--sky-blue-dark`).
  Contraste blanco sobre `#0000ff` ≈ 8,6:1.
- Los tiempos y retrasos de la spec 002 no cambian; el bloque de
  `prefers-reduced-motion` tampoco.

### Sombra (`navbar.css`)
```css
.navbar {
  box-shadow: 0 12px 24px 8px var(--cloud-white-glass);
}
```
- Mismo color que el fondo (`--cloud-white-glass`), desplazada hacia abajo y
  con desenfoque, para que la navbar se funda con la página.
- Como la navbar oculta tiene `opacity: 0`, la sombra también desaparece.

## Animación con scroll
### Fotogramas sin fondo verde
- Los 190 JPG de `Documents/SCROLL` se procesan **una sola vez, fuera de la
  app**, con un script de Python (Pillow, NumPy y SciPy ya instalados en el
  equipo; no son dependencias del proyecto) y se guardan como WebP con
  transparencia en `frontend/public/scroll/`. Se sirven en
  `/scroll/frame-0001.webp` … `/scroll/frame-0190.webp`.
- Recorte por color (chroma key), píxel a píxel, con
  `exceso_verde = G - max(R, B)`:
  - el fondo verde tiene un exceso de 27–53; la cartera y los billetes, ≤ 5;
  - exceso ≤ 12 → opaco; ≥ 28 → transparente; en medio, transparencia gradual
    (bordes suaves);
  - *despill*: `G = min(G, max(R, B) + 6)` para quitar el halo verde de los bordes;
  - filtro de mediana 3×3 en la transparencia para quitar puntos sueltos;
  - **relleno de agujeros**: la tinta verde de los billetes (el "100", la marca
    de agua) también se recortaba; toda zona transparente encerrada de menos de
    4000 px (o de menos de 1500 px si toca el borde) se vuelve opaca.
- Resultado: WebP calidad 80 (alfa 90), ~13 MB en total frente a 27,6 MB de los JPG.
- Se procesa fuera de la app (no en el navegador) para no recalcular cada
  píxel en cada fotograma mientras se hace scroll.
- `frames.ts`:
  - `FRAME_COUNT = 190`;
  - `framePath(index)` → `/scroll/frame-0001.webp` para el índice 0 (número con
    4 cifras);
  - `frameForProgress(progress, count)` → `Math.round(clamp(progress, 0, 1) * (count - 1))`;
  - `scrollProgress(top, height, viewport)` → cuánto se ha recorrido la sección:
    `clamp(-top / (height - viewport), 0, 1)` (0 si `height <= viewport`).

### Componente `ScrollSequence` (`app-scroll-sequence`)
- Plantilla:
  ```html
  <section #section class="scroll-sequence" aria-hidden="true">
    <div class="stage">
      <canvas #canvas width="1280" height="720"></canvas>
    </div>
  </section>
  ```
- Estilos:
  - `.scroll-sequence { position: absolute; top: 0; left: 0; right: 0; z-index: 1; height: var(--sky-hero-height); }`:
    se coloca **encima del cielo** desde el principio de la página y mide lo
    mismo que él, así la animación empieza al cargar y termina con el cielo.
    Al ser `absolute` no ocupa espacio extra (el cielo ya lo ocupa). `z-index: 1`
    la deja sobre el cielo y bajo la navbar (`100`).
  - `.stage { position: sticky; top: 0; height: 100vh; display: grid; place-items: center; }`:
    la cartera se queda fija y centrada mientras se recorre el cielo.
  - `canvas { width: min(90vw, 1100px, calc((100vh - 6rem) * 16 / 9)); aspect-ratio: 16 / 9; }`
    con bordes redondeados y sombra, para que se vea el cielo alrededor.
- Comportamiento:
  - Tras el primer render (`afterNextRender`) obtiene el contexto 2D, carga los
    190 fotogramas con `new Image()` y dibuja el primero cuando carga.
  - Escucha `window:scroll` y `window:resize` con `host`. Cada evento pide un
    `requestAnimationFrame` (como máximo uno pendiente) que calcula
    `scrollProgress` con `getBoundingClientRect()` y dibuja el fotograma de
    `frameForProgress`.
  - Si ese fotograma no ha cargado, dibuja el cargado más cercano.
  - Antes de dibujar un fotograma borra el lienzo (`clearRect`): como los
    fotogramas son transparentes, si no se borra se verían los anteriores debajo.
  - Solo redibuja si el fotograma cambia.
  - Con `matchMedia('(prefers-reduced-motion: reduce)')` dibuja solo el último
    fotograma y no escucha el scroll.
  - En `ngOnDestroy` cancela el `requestAnimationFrame` pendiente.
  - Si el navegador no da contexto 2D, no hace nada (sin errores).

### Página de inicio
- `home.page.html` añade `<app-scroll-sequence />` después del título y el
  estado de la API. Aunque está en la página de inicio, se dibuja encima de
  `sky-hero` (que está en `app.html`) gracias a `position: absolute; top: 0`.
- El alto del cielo (1600px, spec 002) pasa a la variable `--sky-hero-height`, que
  comparten `.sky-hero` y `.scroll-sequence`.

## Pruebas
### Unitarias (`ng test`, Vitest + jsdom)
jsdom no dibuja en `<canvas>` ni carga imágenes: las pruebas sustituyen
`HTMLCanvasElement.prototype.getContext` por un objeto con `drawImage` espiado,
`window.Image` por una clase falsa que permite lanzar `onload` a mano,
`requestAnimationFrame` por una llamada inmediata y `getBoundingClientRect` de
la sección por valores fijos.

- `frames.spec.ts`:
  - `framePath(0)` es `/scroll/frame-0001.webp` y `framePath(189)` es
    `/scroll/frame-0190.webp`;
  - `frameForProgress` da 0 en 0, 189 en 1, 95 en 0,5 y recorta valores fuera
    de 0–1;
  - `scrollProgress` da 0 antes de la sección, 1 al final, 0,5 a la mitad y 0
    si la sección no es más alta que la pantalla.
- `scroll-sequence.spec.ts`:
  - pide los 190 fotogramas (rutas correctas);
  - dibuja el primer fotograma cuando carga;
  - borra el lienzo antes de cada dibujo (`clearRect` antes de `drawImage`);
  - con la página recién cargada (arriba del todo) muestra el fotograma 1 y
    avanza desde el primer scroll;
  - al hacer scroll a la mitad dibuja el fotograma 95;
  - si el fotograma pedido no ha cargado, dibuja el cargado más cercano;
  - con `prefers-reduced-motion` dibuja solo el último fotograma y el scroll no
    cambia nada;
  - la sección tiene `aria-hidden="true"`;
  - sin contexto 2D no lanza errores.
- `home.page.spec.ts`: la página incluye `app-scroll-sequence`.
- `navbar.spec.ts`: las pruebas existentes siguen pasando (los colores y la
  sombra son solo CSS).

jsdom no calcula estilos (colores de hover, sombra, `sticky`); eso se comprueba
en la verificación manual.

### Verificación manual (navegador)
- Hover sobre "Log in" y "Sign up": texto blanco sobre `#0000ff`.
- Al aparecer la navbar se ve la sombra difuminada debajo.
- En `/`, la cartera se ve encima del cielo desde que carga la página; al
  bajar suelta los billetes y se queda fija; al subir, retrocede; al terminar
  el cielo (1600px), la página sigue.
- La cartera y los billetes se ven sobre el cielo, sin verde ni agujeros.
- Con "reducir movimiento" activado se ve el último fotograma quieto.
- En la pestaña Red del navegador, los fotogramas cargan sin errores 404.
