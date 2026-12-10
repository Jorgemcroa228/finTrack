# Tasks 006 - Change Styles

Spec: `spec.md`. Plan: `plan.md`.
Una task a la vez. Marcar con [x] solo cuando sus pruebas pasan.

## Antes de empezar
- [x] T0. Resolver las preguntas abiertas de `spec.md`: dónde va el fondo (1),
      qué botones llevan la ola (2), Bebas Neue en todo o solo títulos (3),
      Google Fonts o archivo local (4) y qué pasa con la spec 004 (5). Si no hay
      respuesta, se usan las opciones por defecto (así se implementó).
      T0 cerrada: el usuario pidió "crea todo lo que falte"; quedan las opciones
      por defecto, que son las implementadas.

## Fuente
- [x] T1. Bebas Neue: `preconnect` + `<link>` de Google Fonts con
      `display=swap` en `index.html`; variable `--font-brand`, `font-family`
      global, `font-family: inherit` en controles y ajustes de tamaño,
      `line-height` y `letter-spacing` en `styles.css`.
      Prueba: `ng test` sigue pasando (cambio de estilos) y `ng build` sin errores.

## Fondo
- [x] T2. Optimizar "Red azul abstracta sobre fondo blanco" a
      `frontend/public/auth-bg.webp` (< 300 KB) y regla `body.has-auth-bg`.
- [x] T3. Helper `useAuthBackground()` en `shared/auth-background.ts` (añade la
      clase al `<body>` y la quita al destruir) y usarlo en `LoginPage` y
      `SignupPage`.
      Prueba: `auth-background.spec.ts`; `login.page.spec.ts` y
      `signup.page.spec.ts` (clase en `<body>` mientras la página existe).

## Formularios
- [x] T4. Tarjeta `.liquid-glass` (vidrio azul, brillo, reflejo, sombra,
      campos claros, versiones sin transparencia / alto contraste / sin
      `backdrop-filter`) y aplicarla en login y signup.
      Prueba: `login.page.spec.ts` y `signup.page.spec.ts` (clase `liquid-glass`).
- [x] T5. Botón `.wave-fill-btn` (ola `#0000d6` que llena todo el botón, texto
      blanco, `:active`, `:disabled`, `prefers-reduced-motion`) y aplicarlo a
      los botones de enviar de login y signup.
      Prueba: `login.page.spec.ts` y `signup.page.spec.ts` (clase `wave-fill-btn`).

- [x] T8. Quitar la ola de todos los botones y reemplazarla por un barrido
      (izquierda → derecha, sale por la derecha): `#0000d6` en Log in / Sign up
      (`.wave-fill-btn`) y celeste en el resto (`.wave-btn`); se elimina
      `wave-roll`.
      Prueba: `ng test` sigue pasando (cambio solo de CSS) y `ng build` sin errores.

- [x] T9. Navbar visible desde el inicio en `/login` y `/signup`
      (`ALWAYS_VISIBLE_PATHS`, margen superior del formulario) y botones de los
      formularios más pequeños y cuadrados con bordes redondeados (10px).
      Prueba: `navbar.spec.ts` (visible en `/login` y `/signup` sin scroll,
      oculta en `/wallets`).

- [x] T10. Formulario a la derecha (antes a la izquierda), vidrio azul oscuro
      con el color del footer transparente (`rgba(12, 74, 110, 0.74)`) y sombra
      del mismo color (texto
      blanco, campos claros, errores en rojo claro) y botones centrados.
      Prueba: `ng test` sigue pasando (cambio solo de CSS) y `ng build` sin errores.

- [x] T11. Formularios con la tarjeta "clay" de adamgiebl (horrible-rabbit-39)
      en azul claro y azul cielo; texto azul oscuro y errores rojo oscuro.
      Prueba: `login.page.spec.ts` y `signup.page.spec.ts` (`clay-card`); suite
      completa en verde (124); `ng build` sin errores. Revisado en Edge sin
      interfaz: contraste del texto ≥ 5,2:1 sobre los píxeles reales.
- [x] T12. Botón de envío de Log in / Sign up con el estilo neumorphism de
      adamgiebl (lucky-donkey-6) en azul claro.
      Prueba: `login.page.spec.ts` y `signup.page.spec.ts` (`neu-btn`); suite
      completa en verde (124). Revisado en Edge sin interfaz.
- [x] T13. Botón Log out cuadrado con bordes redondeados y ola diagonal
      (abajo-derecha → arriba-izquierda) al pasar el mouse, todo en el color
      del footer (`--sky-blue-dark`).
      Prueba: `navbar.spec.ts` (`logout-btn`); suite completa en verde (120).
      Revisado en Edge sin interfaz (capturas de la animación).

## Cierre
- [x] T6. Ejecutar `ng test` completo y `ng build` sin errores.
- [x] T7. Verificación manual en el navegador (lista de `plan.md` → Pruebas →
      Verificación manual) y marcar los criterios de aceptación de `spec.md`.
      Hecho (2026-12-08): Bebas Neue en todo, fondo de red solo en login/signup,
      tarjeta clay y botón neumorphism, botón Log out cuadrado con el color del
      footer.
