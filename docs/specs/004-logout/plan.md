# Plan 004 - Logout (rediseño de Log in y Sign up)

Spec: `spec.md`. Tasks: `tasks.md`.

Solo cambia el frontend (`frontend/`). No hay cambios de backend ni de API.
**No se agregan dependencias**: todo es CSS, Angular (signals, Router) y las
APIs del navegador. No se usa GSAP ni una librería de muelles (*springs*): las
animaciones de esta spec no se arrastran con el dedo, así que bastan
transiciones CSS cortas, que el navegador ya interrumpe y reanuda desde el
valor actual.

## Principios de la skill `apple-design` aplicados
| Principio | Cómo se aplica |
|-----------|----------------|
| Respuesta (§1) | `:active` con `scale(0.97)` en 100 ms; nada espera al `click` |
| Interrumpible (§3) | Solo transiciones CSS (parten del valor actual); sin bloquear la entrada durante una animación |
| Continuidad espacial (§7) | La tarjeta y el selector persisten entre `/login` y `/signup`; la píldora se desliza entre las dos opciones |
| Indicar la dirección (§8) | El contenido entra con un pequeño desplazamiento hacia el lado de la opción elegida |
| Materiales (§12) | Tarjeta de vidrio: `backdrop-filter`, borde superior claro, sombra profunda; se "materializa" al entrar |
| Feedback (§16) | Validación en línea, estado "enviando", error con movimiento lateral |
| Orientación (§16) | Enlace "fintrack" para salir; selector que muestra dónde estás |
| Tipografía (§15) | Título con tracking negativo e interlineado ajustado; espaciado en `rem` |
| Accesibilidad (§14) | `prefers-reduced-motion`, `prefers-reduced-transparency`, `prefers-contrast` |
| Agencia (§16) | Mostrar / ocultar contraseña |

## Archivos que cambian
| Archivo | Cambio |
|---------|--------|
| `frontend/src/app/pages/auth/auth-shell.ts` (+ `.html`, `.css`, `.spec.ts`) | Nuevo: contenedor común (tarjeta, selector, enlace "fintrack", `<router-outlet>`) |
| `frontend/src/app/app.routes.ts` | `login` y `signup` pasan a ser hijas de `AuthShell` |
| `frontend/src/app/pages/login/login.page.ts` / `.html` / `.spec.ts` | Nuevo marcado, mostrar contraseña, estado enviando, sacudida en error, foco inicial |
| `frontend/src/app/pages/signup/signup.page.ts` / `.html` / `.spec.ts` | Igual que login |
| `frontend/src/styles.css` | Sección nueva "Auth": campos, botón principal, botón de mostrar contraseña, sacudida |

## Rutas
```ts
{
  path: '',
  component: AuthShell,
  canActivate: [guestGuard],
  children: [
    { path: 'login', component: LoginPage },
    { path: 'signup', component: SignupPage },
  ],
}
```
- Las URLs no cambian. Al pasar de `/login` a `/signup` Angular **reutiliza**
  `AuthShell` y solo cambia el hijo: la tarjeta y el selector no se destruyen,
  por eso la píldora puede deslizarse.
- La ruta va antes de `''` (inicio) con `pathMatch` por defecto (`prefix`), así
  que `/` sigue llevando al inicio (`AuthShell` solo coincide con sus hijas).

## `AuthShell`
### Disposición
```html
<div class="auth-stage">
  <section class="auth-card" aria-labelledby="auth-title">
    <a routerLink="/" class="auth-brand">fintrack</a>
    <nav class="segmented" aria-label="Cuenta">
      <span class="segmented-pill" [class.is-right]="mode() === 'signup'"></span>
      <a routerLink="/login" routerLinkActive="is-active" ariaCurrentWhenActive="page">Log in</a>
      <a routerLink="/signup" routerLinkActive="is-active" ariaCurrentWhenActive="page">Sign up</a>
    </nav>
    <div class="auth-content" [attr.data-mode]="mode()">
      <router-outlet />
    </div>
  </section>
</div>
```
- `.auth-stage`: `position: absolute; inset: 0 0 auto 0; height: 100vh;
  z-index: 1; display: grid; place-items: center; padding: 1.5rem;` → la tarjeta
  queda centrada **encima del cielo** en la primera pantalla (mismo truco que la
  animación de la spec 003).
- `mode` es un signal (`'login' | 'signup'`) derivado de la URL con
  `toSignal(router.events)` filtrando `NavigationEnd`.

### Material de la tarjeta
```css
.auth-card {
  width: min(100%, 26rem);
  padding: 2rem;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.62);
  backdrop-filter: blur(24px) saturate(180%);
  border: 1px solid rgba(255, 255, 255, 0.5);
  border-top-color: rgba(255, 255, 255, 0.9); /* luz sobre el material */
  box-shadow: 0 30px 60px -20px rgba(12, 74, 110, 0.45);
  animation: card-materialize 300ms ease-out;
}
@keyframes card-materialize {
  from { opacity: 0; transform: scale(0.96); filter: blur(8px); }
}
```
- La entrada es una animación de una sola vez al montar (no se interrumpe por
  gestos), por eso aquí sí sirve `@keyframes`.

### Selector segmentado
- Pista: fondo `rgba(12, 74, 110, 0.08)`, `border-radius: 999px`, dos columnas
  iguales.
- Píldora: blanca con sombra suave, ocupa media pista; `transform:
  translateX(0)` o `translateX(100%)` con `transition: transform 250ms
  cubic-bezier(0.25, 1, 0.5, 1)` (curva rápida al inicio y suave al final). Si se
  cambia de opción a mitad, la transición CSS sigue desde la posición actual.
- Opciones: `:active { transform: scale(0.97) }` en 100 ms; texto
  `--sky-blue-dark`, la activa con `font-weight: 700`.

### Cambio de contenido
- `.auth-content` anima con `@keyframes content-in` de 200 ms (opacidad 0 →
  1 y `translateX(±8px)` → 0, signo según `data-mode`) cada vez que cambia el
  hijo (`<router-outlet>` monta el componente nuevo).
- Altura: `interpolate-size: allow-keywords` y `transition: height 250ms`
  donde el navegador lo soporte; si no, el cambio de altura es inmediato
  (mejora progresiva, sin JavaScript).

### Título
- Cada página tiene su `<h1 id="auth-title">` ("Bienvenido de nuevo" en Log in,
  "Crea tu cuenta" en Sign up): `font-size: 1.75rem; line-height: 1.1;
  letter-spacing: -0.02em; color: var(--sky-blue-dark)`.

## Páginas Log in y Sign up
### Marcado común
- Campos con la clase `.auth-field`; entrada de 2.75rem de alto, `border-radius:
  12px`, fondo `rgba(255,255,255,0.8)`, borde `rgba(12,74,110,0.2)`.
- Foco: anillo `0 0 0 4px rgba(0, 0, 255, 0.25)` y borde `--hover-blue`, sin
  transición (respuesta inmediata).
- Error de campo: borde `--danger` y `aria-invalid="true"`; el mensaje lleva
  `id` y el input `aria-describedby` hacia él.
- Validación al salir del campo: se mantiene la condición `touched` de la spec
  001 (Angular marca `touched` en `blur`).

### Contraseña
- Signal `showPassword = signal(false)`.
- `<input [type]="showPassword() ? 'text' : 'password'">` y, dentro del campo, un
  `<button type="button" class="reveal" [attr.aria-pressed]="showPassword()"
  (click)="showPassword.update(v => !v)">` con texto "Mostrar" / "Ocultar".

### Botón principal (`.auth-submit`)
- Ancho completo, 2.75rem, `border-radius: 12px`, fondo `--hover-blue`, texto
  blanco (contraste ≈ 8,6:1).
- `:active { transform: scale(0.97); transition: transform 100ms ease-out }`.
- Mientras `loading()`: `disabled`, `aria-busy="true"` y texto "Entrando…" /
  "Creando cuenta…". El ancho no cambia porque es de ancho completo.

### Error del backend
- Signal `shake = signal(false)`. En el `error` de la petición: se pone a
  `false` y en el siguiente frame a `true` (para poder repetirla), y se limpia en
  `animationend`.
- `.auth-form.is-shaking { animation: shake 320ms cubic-bezier(0.36, 0.07, 0.19, 0.97) }`
  con desplazamientos decrecientes (−8, 6, −4, 2, 0 px), es decir, amortiguado.
- El mensaje sigue en `<p class="error-banner" role="alert">`.

### Foco inicial
- `afterNextRender(() => firstInput().nativeElement.focus())` con `viewChild`
  al primer campo (correo en Log in, nombre en Sign up).

## Accesibilidad (`styles.css` y `auth-shell.css`)
```css
@media (prefers-reduced-motion: reduce) {
  .auth-card { animation: card-fade 200ms ease-out; }   /* solo opacidad */
  .segmented-pill { transition: none; }
  .auth-content { animation: none; }
  .auth-form.is-shaking { animation: none; }
  .auth-submit:active, .segmented a:active { transform: none; }
}
@media (prefers-reduced-transparency: reduce) {
  .auth-card { background: #fff; backdrop-filter: none; }
}
@media (prefers-contrast: more) {
  .auth-card { background: #fff; backdrop-filter: none; border: 2px solid var(--sky-blue-dark); }
}
```

## Pruebas
### Unitarias (`ng test`, Vitest + jsdom)
jsdom no calcula estilos ni animaciones: las pruebas comprueban estructura,
clases, atributos ARIA y comportamiento. Lo visual va en la verificación manual.

- `auth-shell.spec.ts` (con `provideRouter` y rutas de prueba):
  - muestra el enlace "fintrack" hacia `/` y el selector con "Log in" y "Sign up";
  - en `/login` la opción "Log in" tiene `aria-current="page"` y la píldora no
    tiene `is-right`;
  - al navegar a `/signup` cambia `aria-current`, la píldora tiene `is-right` y
    la tarjeta (`.auth-card`) es **el mismo elemento** (no se recrea);
  - contiene un `<router-outlet>`.
- `app.routes` (en `auth-shell.spec.ts` o `app.spec.ts`): `/login` y `/signup`
  cargan dentro de `AuthShell` y siguen protegidas por `guestGuard` (con sesión
  redirigen a `/wallets`).
- `login.page.spec.ts` (las 3 pruebas existentes siguen pasando, adaptando
  selectores si hace falta), y además:
  - el foco inicial está en el campo correo;
  - "Mostrar" cambia el `type` a `text` y `aria-pressed` a `true`; "Ocultar" lo
    devuelve;
  - mientras la petición está pendiente el botón está deshabilitado, con
    `aria-busy="true"` y el texto "Entrando…";
  - con error del backend el formulario tiene `is-shaking` y el mensaje
    `role="alert"`; tras `animationend` se quita `is-shaking`;
  - un campo inválido tocado tiene `aria-invalid="true"` y `aria-describedby`
    hacia su mensaje.
- `signup.page.spec.ts` (las 3 existentes siguen pasando), y además: foco en
  nombre, mostrar/ocultar, "Creando cuenta…", sacudida con el 409.

### Verificación manual (navegador)
- `/login` y `/signup` muestran la tarjeta de vidrio encima del cielo sin scroll.
- El selector desliza la píldora; cambiar rápido varias veces no da saltos.
- Botones y selector se hunden al presionar.
- Error de login: la tarjeta hace el "no" lateral y muestra el mensaje.
- Activar "reducir movimiento" (Windows: Configuración → Accesibilidad →
  Efectos visuales → Efectos de animación) y comprobar que no hay escalas,
  deslizamientos ni sacudidas.
- Activar "reducir transparencia" (Windows: Efectos de transparencia) y
  comprobar que la tarjeta es sólida.
- Recorrer todo con Tab: foco visible en enlaces, selector, campos, mostrar
  contraseña y botón.
- Revisar la animación a cámara lenta en DevTools (pestaña Animations, 10 %).
