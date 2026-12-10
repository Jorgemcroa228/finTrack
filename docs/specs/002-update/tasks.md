# Tasks 002 - Update

Spec: `spec.md`. Plan: `plan.md`.
Una task a la vez. Marcar con [x] solo cuando sus pruebas pasan.

## Antes de empezar
- [x] T0. Resolver las preguntas abiertas de `spec.md` (la 2 ya está resuelta;
      la 1 y la 3 se implementaron con la opción por defecto):
      comportamiento de la navbar al cargar (1), código del botón "Hover me" (2),
      páginas con `sky.jpg` (3) y número de la spec de movimientos (4).
      Si los movimientos pasan a la 003, actualizar `docs/product.md` y la
      pregunta 3 de `docs/specs/001-login/spec.md`.
      T0 cerrada: el usuario pidió "crea todo lo que falte"; quedan las opciones
      por defecto, que son las implementadas.

## Frontend
- [x] T1. Navbar que aparece al hacer scroll: signal `visible` (umbral 300px),
      `host` con `(window:scroll)`, clase `is-visible` e `inert` en
      `navbar.html`; `navbar.css` con `position: fixed`, `opacity: 0` /
      `opacity: 1`, fondo `--cloud-white-glass` y transición desactivada con
      `prefers-reduced-motion`. Añadir `--cloud-white-glass` en `styles.css`.
      Prueba: `navbar.spec.ts` (oculta al cargar, oculta en 299, visible en 300,
      se oculta al subir, visible si carga con scroll) y las existentes siguen
      pasando.
- [x] T2. Imagen de fondo: copiar `sky.jpg` a `frontend/public/`, clase
      `.sky-hero` (1600px, `cover`, fondo `--sky-blue` de respaldo) en
      `styles.css` y banda `data-testid="sky-hero"` en `app.html`.
      Prueba: `app.spec.ts` muestra la banda.
- [x] T3. Botones "Log in" y "Sign up": clase `.sky-btn` en `styles.css` con el
      diseño del botón "Hover me" de joe-watson-sbf en azul claro, foco visible
      y versión sin animación para `prefers-reduced-motion`; cambiar
      `wave-btn` por `sky-btn` en esos dos enlaces de `navbar.html`.
      Prueba: `navbar.spec.ts` (sin sesión "Log in"/"Sign up" usan `sky-btn`;
      con sesión "Log out" sigue con `wave-btn`).

## Cierre
- [x] T4. Ejecutar `ng test` completo y `ng build` sin errores.
- [x] T5. Verificación manual en el navegador (lista de `plan.md` → Pruebas →
      Verificación manual) y marcar los criterios de aceptación de `spec.md`.
      Hecho (2026-12-08): navbar oculta arriba en el inicio, visible a 1100 px, se
      oculta al subir; `sky.jpg` solo en el inicio; resto de páginas con navbar
      desde arriba (spec 009).
