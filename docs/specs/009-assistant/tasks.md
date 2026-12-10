# Tasks 009 - Assistant

Spec: `spec.md`. Plan: `plan.md`.
Una task a la vez. Marcar con [x] solo cuando sus pruebas pasan.

## Antes de empezar
- [x] T0. Resolver las preguntas abiertas de `spec.md` (2026-12-08): `fixed`,
      sin fondo, visible también en `/assistant`, sin sesión lleva a login.

## Ruta actual
- [x] T1. Extraer `currentPathSignal()` a `core/routing/current-path.ts` y
      usarla en el navbar (sin cambiar su comportamiento).
      Prueba: `current-path.spec.ts` (ruta inicial, cambia al navegar, sin
      query ni hash) y `navbar.spec.ts` sigue en verde.

## Botón del asistente
- [x] T2. Componente `AssistantFab`: enlace a `/assistant` con
      `aria-label="Abrir el asistente"`, visible en todas las páginas.
      Prueba: `assistant-fab.spec.ts` (enlace y `href`, sigue visible en
      `/assistant`, clic navega).
- [x] T3. Estilos: fijo abajo a la derecha, 90 × 90 px, sin fondo,
      loader `Nawsome_purple-mule-73` adaptado con atribución, foco visible,
      sin giro con movimiento reducido, más arriba en móvil (≤ 720 px).
      Prueba: `assistant-fab.spec.ts` (la animación tiene `aria-hidden`);
      `ng build` sin errores.
- [x] T4. Colocar `<app-assistant-fab />` en `app.html`.
      Prueba: `app.spec.ts` (la app renderiza el botón).

## Navbar en `/assistant`
- [x] T5. Añadir `'/assistant'` a `ALWAYS_VISIBLE_PATHS`.
      Prueba: `navbar.spec.ts` (visible arriba en `/assistant`; oculto arriba
      en `/wallets`).
- [x] T6. `AppShell` con clase `has-navbar` en `/assistant`: espacio arriba y
      menú lateral debajo del navbar.
      Prueba: `app-shell.spec.ts` (`has-navbar` en `/assistant`, no en
      `/dashboard`).

## Navbar en `/account` (cambio pedido el 2026-12-08)
- [x] T9. Añadir `'/account'` a `ALWAYS_VISIBLE_PATHS` y dejar sitio arriba
      (`.page.has-navbar` en `styles.css`, clase en `account.page.html`).
      Prueba: `navbar.spec.ts` (visible arriba en `/account`) y
      `account.page.spec.ts` (`has-navbar` en el `<main>`). Revisado en Edge
      sin interfaz: el navbar no tapa "Mi cuenta" de 320 a 1280 px.

## Navbar en todas las páginas menos la principal (cambio pedido el 2026-12-08)
- [x] T10. Navbar visible desde arriba en todas las páginas menos `/` (que
      sigue con 1100 px) y espacio arriba en `.page` y `AppShell`; sustituye a
      T5, T6 y T9.
      Prueba: `navbar.spec.ts` reescrito; suite completa en verde (120).
      Revisado en Edge sin interfaz a 390 y 1280 px en `/`, `/login`,
      `/signup`, `/wallets`, `/account`, `/admin/users`, `/dashboard`,
      `/incomes`, `/expenses` y `/assistant`: el navbar nunca tapa el título.

## Cierre
- [x] T7. Suite completa `ng test` en verde.
- [x] T8. Verificación manual (lista en la sección Pruebas de `plan.md`).
      Revisado con Edge sin interfaz (2026-12-08) en `/`, `/login` y
      `/assistant` a 1280 y 390 px: botón de 90 × 90 px fijo abajo a la
      derecha, navbar visible arriba en `/assistant`, en móvil el botón queda
      sobre el menú inferior. Se corrigió que en pantallas ≤ 560 px el navbar
      (dos líneas, 104 px) tapaba el título. Falta: revisión del usuario y
      decidir el contraste sobre el footer (la forma negra se ve poco sobre el
      azul oscuro). T7: 124 pruebas en verde (con T9).
      Hecho (2026-12-08): botón 90 × 90 abajo a la derecha; navbar visible y sin tapar
      el título en login, dashboard, asistente y cuenta. Queda como decisión de
      diseño el contraste de la forma negra sobre el footer.
