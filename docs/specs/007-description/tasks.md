# Tasks 007 - Description

Spec: `spec.md`. Plan: `plan.md`.
Una task a la vez. Marcar con [x] solo cuando sus pruebas pasan.

## Antes de empezar
- [x] T0. Resolver las preguntas abiertas de `spec.md`: criterio "API: ok" de la
      spec 000 (1), cuándo entra el texto (2) y contenido extra del footer (3).
      Si no hay respuesta, se usan las opciones por defecto (así se implementó).
      T0 cerrada: el usuario pidió "crea todo lo que falte"; quedan las opciones
      por defecto, que son las implementadas.

## Página de inicio
- [x] T1. Quitar el título "fintrack" y "API: ok" (sin `ApiService` ni GSAP en
      `HomePage`) y añadir el bloque "Toma el control de tus finanzas." /
      "Pequeños registros, grandes logros." con su diseño.
      Prueba: `home.page.spec.ts` (sin "API:", sin petición a `/api/sunny`,
      título y párrafo presentes, cielo y cartera siguen).
- [x] T2. Animación de derecha a izquierda al entrar en pantalla
      (`IntersectionObserver`, una sola vez, párrafo con retraso) y versión con
      reducir movimiento.
      Prueba: `home.page.spec.ts` (`is-visible` al disparar el observador,
      desconexión, visible desde el inicio con reducir movimiento).

## Footer
- [x] T3. Componente `Footer` con marca, secciones según sesión, "Lo que
      ofrece", mensaje de confianza y año; estilos y versión móvil.
      Prueba: `footer.spec.ts`.
- [x] T4. Añadir `<app-footer />` en `app.html` y el espacio para la barra
      inferior móvil de las páginas privadas.
      Prueba: `app.spec.ts` (el shell incluye el footer).

## Navbar
- [x] T7. En la página de inicio la navbar aparece a los 1100px de scroll
      (`HOME_SHOW_AFTER_PX`); el resto de páginas sigue en 300px.
      Prueba: `navbar.spec.ts` (inicio: oculta en 1099, visible en 1100).

## Cierre
- [x] T5. Ejecutar `ng test` completo y `ng build` sin errores.
- [x] T6. Verificación manual en el navegador (lista de `plan.md` → Pruebas →
      Verificación manual) y marcar los criterios de aceptación de `spec.md`.
      Hecho (2026-12-08): sin "fintrack / API: ok", mensaje "Toma el control de tus
      finanzas." presente, footer en las páginas.
