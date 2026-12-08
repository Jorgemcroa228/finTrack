# Plan 007 - Description

Spec: `spec.md`. Tasks: `tasks.md`.

Solo cambia el frontend. **No se agregan dependencias.** La animación se hace
con CSS e `IntersectionObserver` (API del navegador); GSAP deja de usarse en la
página de inicio (sigue instalado; quitarlo sería otro cambio a aprobar).

## Archivos que cambian
| Archivo | Cambio |
|---------|--------|
| `frontend/src/app/pages/home/home.page.html` / `.ts` / `.css` / `.spec.ts` | Quitar título y "API: ok"; bloque de mensaje con animación |
| `frontend/src/app/layout/footer/footer.ts` (+ `.html`, `.css`, `.spec.ts`) | Nuevo: footer común |
| `frontend/src/app/app.ts` / `app.html` / `app.spec.ts` | Incluir `<app-footer />` después del `<router-outlet>` |
| `frontend/src/app/layout/app-shell/app-shell.css` | Espacio para que el menú inferior móvil no tape el footer |

## Mensaje de la página de inicio
### Marcado
```html
<div class="sky-hero" ...></div>
<section class="tagline" #tagline [class.is-visible]="visible()" aria-labelledby="tagline-title">
  <h1 id="tagline-title" class="tagline-title">Toma el control de tus finanzas.</h1>
  <span class="tagline-accent" aria-hidden="true"></span>
  <p class="tagline-text">Pequeños registros, grandes logros.</p>
</section>
<app-scroll-sequence />
```
- `HomePage` deja de inyectar `ApiService` y de usar GSAP; ya no hay
  `apiStatus` ni `#title`.
- El título pasa a ser el `<h1>` de la página (antes era "fintrack").

### Animación (de derecha a izquierda, una vez)
- `visible = signal(false)`. Tras el primer render (`afterNextRender`) se crea un
  `IntersectionObserver` sobre la sección con `threshold: 0.3`; al entrar en
  pantalla pone `visible` a `true` y se desconecta. Se desconecta también en
  `DestroyRef.onDestroy`.
- Si no existe `IntersectionObserver` o el usuario pide reducir movimiento,
  `visible` empieza en `true`.
- CSS (solo `transform` y `opacity`, que anima la GPU):
  ```css
  .tagline-title, .tagline-accent, .tagline-text {
    opacity: 0;
    transform: translateX(48px);              /* empieza a la derecha */
    transition: opacity 600ms cubic-bezier(0.23, 1, 0.32, 1),
                transform 600ms cubic-bezier(0.23, 1, 0.32, 1);
  }
  .tagline-accent { transition-delay: 80ms; }
  .tagline-text   { transition-delay: 160ms; }  /* el párrafo llega después */
  .tagline.is-visible :is(.tagline-title, .tagline-accent, .tagline-text) {
    opacity: 1;
    transform: none;
  }
  @media (prefers-reduced-motion: reduce) {
    .tagline-title, .tagline-accent, .tagline-text { transform: none; transition: opacity 200ms ease; }
  }
  ```
  La curva sale rápido y frena al final (entrada), así se siente ágil sin ser brusca.

### Diseño
- Sección: `min-height: 70vh`, contenido centrado vertical, `max-width: 1100px`,
  margen lateral `clamp(1.5rem, 6vw, 5rem)`, texto alineado a la izquierda
  (se lee mejor que centrado en un titular largo).
- Título: `font-size: clamp(2.75rem, 8vw, 6.5rem)`, `line-height: 0.95`,
  `letter-spacing: 0.01em`, color `--sky-blue-dark`, `text-wrap: balance`.
- Acento: barra de `4rem × 6px`, `border-radius: 999px`, color `--wave-blue`.
- Párrafo: `font-size: clamp(1.25rem, 3vw, 2rem)`, color `--sky-blue-text`
  (`#075985` sobre `#f8fafc` ≈ 7:1).

## Navbar en la página de inicio (1100px)
- `navbar.ts`: constante `HOME_SHOW_AFTER_PX = 1100`; se guarda `scrollY` en un
  signal y `threshold = computed(() => path() === '/' ? 1100 : 300)`;
  `visible = ALWAYS_VISIBLE_PATHS.includes(path()) || scrollY() >= threshold()`.
  `visible` solo cambia al cruzar el umbral, así que la vista no se repinta en
  cada píxel de scroll.
- Prueba en `navbar.spec.ts`: en `/`, oculta a 300 y 1099, visible a 1100 y
  oculta al volver a 500; las pruebas de 300px se hacen en `/wallets`.

## Footer (`layout/footer`)
- Componente `Footer` (`app-footer`) con `AuthService.isLoggedIn` para elegir los
  enlaces y `year = new Date().getFullYear()`.
- Estructura:
  ```html
  <footer class="site-footer">
    <div class="cols">
      <div class="brand-col">
        <a routerLink="/" class="brand">fintrack</a>
        <p>Sistema de gestión de gastos personales.</p>
        <p class="trust">Tus datos son solo tuyos: nadie más puede verlos.</p>
      </div>
      <nav aria-label="Secciones"> <h2>Secciones</h2> <ul>… enlaces según sesión …</ul> </nav>
      <div> <h2>Lo que ofrece</h2> <ul>… 3 frases …</ul> </div>
    </div>
    <p class="copy">© {{ year }} FinTrack</p>
  </footer>
  ```
- Estilos: fondo `--sky-blue-dark` (`#0c4a6e`), texto blanco y enlaces
  `--sky-blue-light` (contraste ≥ 4,5:1), subrayado al hover/focus, foco visible;
  `display: grid; grid-template-columns: repeat(auto-fit, minmax(14rem, 1fr))`
  (en móvil se apilan solas).
- En `app.html`: `<app-navbar /> <router-outlet /> <app-footer />`.
- Páginas privadas en móvil (≤ 720px): el menú inferior es `fixed`; se añade
  `padding-bottom` al footer en ese tamaño (`4.5rem`) para que no quede debajo
  de la barra.
- `/login` y `/signup` (fondo de red azul): el footer va con su fondo sólido,
  así se lee sobre la imagen.

## Pruebas
### Unitarias (`ng test`, Vitest + jsdom)
jsdom no tiene `IntersectionObserver`: la prueba lo sustituye por una clase
falsa que guarda el callback para dispararlo a mano. No calcula estilos ni
animaciones, eso va a la verificación manual.
- `home.page.spec.ts`:
  - ya no aparecen "fintrack" ni "API:" y **no** se pide `/api/sunny`
    (`HttpTestingController.verify()` sin peticiones);
  - aparecen el título "Toma el control de tus finanzas." (como `<h1>`) y el
    párrafo "Pequeños registros, grandes logros.";
  - antes de entrar en pantalla la sección no tiene `is-visible`; al disparar el
    observador con `isIntersecting: true`, la tiene y el observador se desconecta;
  - con reducir movimiento (o sin `IntersectionObserver`) tiene `is-visible` desde el inicio;
  - sigue mostrando la banda del cielo y `app-scroll-sequence`.
- `footer.spec.ts`:
  - muestra la marca, la frase, el mensaje de confianza y "© {año actual} FinTrack";
  - sin sesión: enlaces Inicio, Log in, Sign up;
  - con sesión: Dashboard, Ingresos, Gastos, Asistente, Billeteras, Cuenta;
  - muestra las 3 frases de "Lo que ofrece".
- `app.spec.ts`: el shell incluye `app-footer` después del `router-outlet`.

### Verificación manual (navegador)
- Inicio: tras el cielo y la cartera ya no está "fintrack / API: ok"; al bajar,
  el título entra de derecha a izquierda y luego el párrafo; al subir y volver a
  bajar no se repite.
- "Reducir movimiento" activado: el texto aparece sin desplazarse.
- Footer al final de todas las páginas; enlaces distintos con y sin sesión.
- Móvil (DevTools, 375px): el título no corta palabras, el footer se apila y
  la barra inferior de las páginas privadas no lo tapa.
