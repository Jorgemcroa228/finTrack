# Tasks 003 - Changes

Spec: `spec.md`. Plan: `plan.md`.
Una task a la vez. Marcar con [x] solo cuando sus pruebas pasan.

## Antes de empezar
- [x] T0. Resolver las preguntas abiertas de `spec.md`: dónde va la animación
      (1), duración del scroll (2), todos los fotogramas o uno de cada dos (3) y
      número de la spec de movimientos (4). Si no hay respuesta, se usan las
      opciones por defecto (fotogramas: se usan los 190).
      T0 cerrada: el usuario pidió "crea todo lo que falte"; quedan las opciones
      por defecto, que son las implementadas.

## Navbar
- [x] T1. Hover de "Log in" y "Sign up": variable `--hover-blue: #0000ff` en
      `styles.css`; línea y relleno de `.sky-btn` en `--hover-blue` y texto
      blanco en `:hover` / `:focus-visible`.
      Prueba: `navbar.spec.ts` sigue pasando (cambio solo de CSS).
- [x] T2. Sombra de la navbar: `box-shadow` inferior con `--cloud-white-glass`
      en `navbar.css`.
      Prueba: `navbar.spec.ts` sigue pasando (cambio solo de CSS).

## Scroll
- [x] T3. Copiar `Documents/SCROLL/frame-0001.jpg` … `frame-0190.jpg` a
      `frontend/public/scroll/` y crear `frames.ts` (`FRAME_COUNT`,
      `framePath`, `frameForProgress`, `scrollProgress`).
      Prueba: `frames.spec.ts`.
- [x] T4. Componente `ScrollSequence`: sección alta con `<canvas>`
      sticky, carga de fotogramas, dibujo según el scroll con
      `requestAnimationFrame`, fotograma cargado más cercano, modo
      `prefers-reduced-motion` y limpieza en `ngOnDestroy`.
      Prueba: `scroll-sequence.spec.ts`.
- [x] T5. Añadir `<app-scroll-sequence />` a la página de inicio.
      Prueba: `home.page.spec.ts`.

- [x] T8. Cartera encima del cielo y animación desde que carga la página:
      `--sky-hero-height: 1600px` en `styles.css` (alto del cielo, el mismo de la spec 002);
      `.scroll-sequence` en `position: absolute; top: 0` con el alto del cielo y
      `.stage` sticky que centra el `<canvas>`.
      Prueba: `scroll-sequence.spec.ts` (fotograma 1 al cargar y avance desde el
      primer scroll) y el resto siguen pasando.

- [x] T9. Quitar el fondo verde de la cartera: procesar los 190 fotogramas a
      WebP transparente (chroma key, despill y relleno de agujeros) en
      `frontend/public/scroll/`, `framePath` con `.webp` y `clearRect` antes de
      cada `drawImage`; quitar sombra y bordes del `<canvas>`.
      Prueba: `frames.spec.ts` (rutas `.webp`) y `scroll-sequence.spec.ts`
      (borra antes de dibujar).

## Cierre
- [x] T6. Ejecutar `ng test` completo y `ng build` sin errores.
- [x] T7. Verificación manual en el navegador (lista de `plan.md` → Pruebas →
      Verificación manual) y marcar los criterios de aceptación de `spec.md`.
      Hecho (2026-12-08): billetera transparente encima del cielo, lienzo detrás del
      título con z-index mayor, fotogramas desde la carga (ver también spec 008).
