# Plan 008 - Add Title

Spec: `spec.md`. Tasks: `tasks.md`.

Solo cambia el frontend (página de inicio). **No se agregan dependencias**: la
fuente Anton se añade al mismo `<link>` de Google Fonts que ya carga Bebas Neue
(spec 006). Este plan sigue las opciones por defecto de las preguntas abiertas
(título debajo de la cartera, sombra en las letras, FINTRACK como `<h1>`).

## Archivos que cambian
| Archivo | Cambio |
|---------|--------|
| `frontend/src/index.html` | Añadir `family=Anton` al `<link>` de Google Fonts |
| `frontend/src/styles.css` | Variable `--font-title` |
| `frontend/src/app/pages/home/scroll-sequence/scroll-sequence.html` / `.css` / `.ts` / `.spec.ts` | Hueco para el título, retraso de 2 s, `aria-hidden` solo en el lienzo |
| `frontend/src/app/pages/home/home.page.html` / `.css` / `.spec.ts` | Título FINTRACK proyectado; mensaje de la 007 pasa a `<h2>` |

## Fuente Anton
- `index.html`: `https://fonts.googleapis.com/css2?family=Anton&family=Bebas+Neue&display=swap`.
- `styles.css`: `--font-title: 'Anton', 'Bebas Neue', Impact, sans-serif;`
  (si Anton no carga, se usa Bebas Neue y luego Impact; nunca texto invisible
  gracias a `display=swap`).

## Título debajo de la cartera
- La cartera y su escenario fijo (`.stage`, `position: sticky`) viven en
  `ScrollSequence`. Para que el título quede **debajo y se mueva con ella**, el
  componente acepta contenido proyectado:
  ```html
  <!-- scroll-sequence.html -->
  <section #section class="scroll-sequence">
    <div class="stage">
      <canvas #canvas width="1280" height="720" aria-hidden="true" [class.is-ready]="ready()"></canvas>
      <ng-content />
    </div>
  </section>
  ```
  ```html
  <!-- home.page.html -->
  <app-scroll-sequence>
    <h1 class="brand-title">FINTRACK</h1>
  </app-scroll-sequence>
  ```
- `aria-hidden="true"` pasa de la `<section>` al `<canvas>`: así el `<h1>`
  proyectado sí lo leen los lectores de pantalla.
- `.stage` sigue siendo `display: grid; place-items: center`. El lienzo y el
  título comparten la **misma celda** (`grid-area: 1 / 1`), así el título queda
  centrado y quieto, y el lienzo encima:
  - `canvas { position: relative; z-index: 2; }`
  - `.brand-title { position: relative; z-index: 1; }` (en `home.page.css`, porque
    el contenido proyectado lleva los estilos de la página que lo declara).
- El lienzo vuelve a su tamaño original (`calc((100vh - 6rem) * 16 / 9)`), ya no
  tiene que dejar sitio debajo.
- (Primera versión: columna con el título debajo de la cartera; cambiado a
  petición del usuario.)

### Estilo del título (`home.page.css`, se aplica al contenido proyectado)
```css
.brand-title {
  --brand-title-size: clamp(4.5rem, 20vw, 18rem);  /* más grande: va detrás de la cartera (agrandado a petición del usuario) */
  margin: 0;
  font-family: var(--font-title);
  font-size: var(--brand-title-size);
  font-weight: 400;
  line-height: 1;
  letter-spacing: 0.04em;
  color: #fff;
  text-shadow:
    0 2px 0 var(--sky-blue-dark),        /* borde inferior nítido */
    0 6px 18px rgba(12, 74, 110, 0.85);  /* sombra azul oscuro difuminada */
  white-space: nowrap;
}
```
- La sombra azul oscuro es lo que da contraste al blanco sobre el celeste del
  cielo (el blanco solo sobre `#87ceeb` no llega a 2:1).

## Cartera con 2 segundos de retraso (`ScrollSequence`)
- Constante `WALLET_DELAY_MS = 2000` y signal `ready = signal(false)`.
- En `afterNextRender` (junto con la carga de fotogramas, que **empieza ya** para
  que a los 2 s estén listos) se programa `setTimeout(() => ready.set(true), 2000)`;
  se cancela en `ngOnDestroy`.
- El dibujo según el scroll sigue funcionando durante la espera, así que al
  aparecer ya muestra el fotograma correcto.
- CSS del lienzo:
  ```css
  canvas { opacity: 0; transition: opacity 500ms ease-out; }
  canvas.is-ready { opacity: 1; }
  @media (prefers-reduced-motion: reduce) { canvas { transition: none; } }
  ```
  Solo cambia `opacity`: el lienzo ya ocupa su espacio, el título no salta.

## Mensaje de la spec 007
- `home.page.html`: "Toma el control de tus finanzas." pasa de `<h1>` a `<h2>`
  con la misma clase `tagline-title` (mismo aspecto).

## Pruebas
### Unitarias (`ng test`, Vitest + jsdom; se espía `setTimeout` para ejecutar a mano el temporizador de 2000 ms)
- `scroll-sequence.spec.ts`:
  - se programa un temporizador de 2000 ms; el lienzo no tiene `is-ready` antes
    de que se cumpla y la tiene después;
  - los fotogramas se piden desde el inicio (no esperan los 2 s);
  - el `setTimeout` se cancela al destruir el componente;
  - el contenido proyectado aparece dentro de `.stage`, después del lienzo;
  - `aria-hidden="true"` está en el lienzo y no en la sección;
  - las pruebas existentes siguen pasando.
- `home.page.spec.ts`:
  - hay un único `<h1>` y dice "FINTRACK", dentro de `app-scroll-sequence`;
  - el mensaje "Toma el control de tus finanzas." es un `<h2>`;
  - las pruebas de la spec 007 siguen pasando (ajustando `h1` → `h2`).

jsdom no carga fuentes ni calcula sombras u opacidad: eso va a la verificación manual.

### Verificación manual (navegador)
- Al abrir `/`: "FINTRACK" visible de inmediato, centrado, en blanco, Anton,
  con sombra azul oscuro; la cartera aparece a los 2 s con un fundido **por
  encima** del título, y el título no se mueve.
- Bajar por el cielo: cartera y título se quedan fijos juntos.
- Hacer scroll antes de los 2 s: la cartera aparece en el fotograma correcto.
- "Reducir movimiento": aparece a los 2 s sin fundido.
- Móvil (375px): "FINTRACK" en una línea, sin cortarse.
- DevTools → Rendered Fonts: el título usa Anton.
