# Tasks 004 - Logout (rediseño de Log in y Sign up)

Spec: `spec.md`. Plan: `plan.md`.
Una task a la vez. Marcar con [x] solo cuando sus pruebas pasan.

> **Estado (2026-12-08): no se implementa.** Esta spec nunca se aprobó y su
> diseño (tarjeta de vidrio blanca, selector segmentado) quedó reemplazado por
> la spec 006 (tarjeta clay, botón neumorphism, fondo de red), que el usuario
> pidió después. Construirla desharía esos cambios. Pendiente de confirmar con
> el usuario si se descarta o si se toman solo sus mejoras de accesibilidad
> (mostrar contraseña, "Entrando…", foco inicial, `aria-invalid`).

## Antes de empezar
- [ ] T0. Resolver las preguntas abiertas de `spec.md`: nombre de la carpeta
      (1), cielo debajo de la tarjeta (2), color del botón principal (3) y
      número de la spec de movimientos (4). Si no hay respuesta, se usan las
      opciones por defecto.

## Contenedor
- [ ] T1. `AuthShell`: tarjeta de vidrio encima del cielo (`.auth-stage`
      absoluta, centrada), enlace "fintrack", selector segmentado con píldora
      deslizante, `mode` derivado de la URL y `<router-outlet>`; animaciones de
      entrada y de cambio de contenido.
      Prueba: `auth-shell.spec.ts` (enlace, selector, `aria-current`, píldora
      `is-right`, la tarjeta no se recrea al cambiar de ruta).
- [ ] T2. Rutas: `login` y `signup` como hijas de `AuthShell` con `guestGuard`
      en el padre.
      Prueba: `/login` y `/signup` cargan dentro de `AuthShell`; con sesión
      redirigen a `/wallets`; `app.spec.ts` y `auth.guard.spec.ts` siguen pasando.

## Formularios
- [ ] T3. Estilos comunes en `styles.css` (sección "Auth"): `.auth-field`,
      foco, estado de error, `.reveal`, `.auth-submit` con `:active`, sacudida
      y bloques `prefers-reduced-motion`, `prefers-reduced-transparency` y
      `prefers-contrast`.
      Prueba: las pruebas existentes siguen pasando (cambio solo de CSS).
- [ ] T4. Log in: nuevo marcado y título, mostrar/ocultar contraseña, botón
      "Entrando…" con `aria-busy`, sacudida en error, `aria-invalid` /
      `aria-describedby` y foco inicial en correo.
      Prueba: `login.page.spec.ts` (3 existentes + nuevas).
- [ ] T5. Sign up: lo mismo que T4 con "Creando cuenta…" y foco inicial en nombre.
      Prueba: `signup.page.spec.ts` (3 existentes + nuevas).

## Cierre
- [ ] T6. Ejecutar `ng test` completo y `ng build` sin errores.
- [ ] T7. Verificación manual en el navegador (lista de `plan.md` → Pruebas →
      Verificación manual) y marcar los criterios de aceptación de `spec.md`.
