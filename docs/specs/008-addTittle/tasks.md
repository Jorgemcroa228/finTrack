# Tasks 008 - Add Title

Spec: `spec.md`. Plan: `plan.md`.
Una task a la vez. Marcar con [x] solo cuando sus pruebas pasan.

## Antes de empezar
- [x] T0. Resolver las preguntas abiertas de `spec.md`: título debajo o detrás
      de la cartera (1), sombra en las letras o en una caja (2) y FINTRACK como
      `<h1>` con el mensaje de la 007 como `<h2>` (3). Si no hay respuesta, se
      usan las opciones por defecto (así se implementó).
      T0 cerrada: el usuario pidió "crea todo lo que falte"; quedan las opciones
      por defecto, que son las implementadas.

## Título
- [x] T1. Fuente Anton: añadirla al `<link>` de Google Fonts y crear
      `--font-title` en `styles.css`.
      Prueba: `ng build` sin errores.
- [x] T2. `ScrollSequence` acepta contenido proyectado bajo el lienzo
      (`<ng-content />`, escenario en columna, lienzo que deja sitio al título)
      y `aria-hidden` pasa al `<canvas>`.
      Prueba: `scroll-sequence.spec.ts` (contenido proyectado tras el lienzo,
      `aria-hidden` en el lienzo y no en la sección).
- [x] T3. Título "FINTRACK" en `home.page.html` (blanco, Anton, sombra azul
      oscuro, adaptable a móvil) y mensaje de la 007 como `<h2>`.
      Prueba: `home.page.spec.ts` (único `<h1>` "FINTRACK", mensaje en `<h2>`).

## Cartera
- [x] T4. La cartera aparece a los 2 s (`WALLET_DELAY_MS`, clase `is-ready`,
      fundido de opacidad, sin fundido con reducir movimiento, temporizador
      cancelado al destruir); los fotogramas se cargan desde el inicio.
      Prueba: `scroll-sequence.spec.ts` (temporizador de 2000 ms: sin `is-ready`
      antes, con ella al cumplirse; fotogramas pedidos al inicio; temporizador
      cancelado al destruir).

- [x] T7. Título centrado y estático **detrás** de la cartera: lienzo y título en
      la misma celda del grid, `z-index` 2 para la cartera y 1 para el título.
      Prueba: `scroll-sequence.spec.ts` y `home.page.spec.ts` siguen pasando
      (cambio de CSS) y `ng build` sin errores.

## Cierre
- [x] T5. Ejecutar `ng test` completo y `ng build` sin errores.
- [x] T6. Verificación manual en el navegador (lista de `plan.md` → Pruebas →
      Verificación manual) y marcar los criterios de aceptación de `spec.md`.
      Hecho (2026-12-08): un solo `<h1>` "FINTRACK" en Anton blanco, billetera oculta
      antes de 2 s y visible después, lienzo encima del título.
