# 004 - Logout (rediseño de Log in y Sign up)

Plan: `plan.md`. Tasks: `tasks.md`.

"Logout" se refiere a las pantallas que ve quien **no tiene sesión**: `/login` y
`/signup`. Esta spec las rediseña siguiendo los principios de diseño de Apple
(skill `apple-design`, basada en las charlas de diseño de la WWDC): respuesta
inmediata, materiales translúcidos, continuidad espacial, animaciones que se
pueden interrumpir y respeto por las preferencias de accesibilidad.

Es un cambio solo de frontend: no cambia el backend, la API ni las reglas de
validación de la spec 001.

## Problema actual
- El formulario aparece **debajo** de la imagen del cielo (1600px): al abrir
  `/login` solo se ve cielo y hay que bajar para encontrarlo.
- La navbar está oculta hasta bajar 300px (spec 002), así que en `/login` no hay
  forma visible de volver al inicio ni de pasar a Sign up sin buscar.
- Log in y Sign up son dos páginas sueltas: al cambiar de una a otra todo
  desaparece y vuelve a aparecer, sin relación espacial.
- El botón de enviar solo reacciona al soltar el clic y no muestra que está
  trabajando más allá de desactivarse.

## Alcance
| Incluye | No incluye |
|---------|------------|
| Diseño de `/login` y `/signup` | Cambios en la API o en las validaciones |
| Tarjeta translúcida sobre el cielo | Recuperar contraseña, login con Google, "recordarme" |
| Selector "Log in / Sign up" en la tarjeta | Cambiar la navbar o la página de inicio |
| Mostrar / ocultar contraseña | Otras páginas (`/wallets`, `/account`, `/admin`) |
| Animaciones de entrada, cambio y error | Sonido o vibración |

## Historias
- Como visitante, quiero ver el formulario de Log in nada más abrir `/login`,
  encima del cielo, sin tener que bajar.
- Como visitante, quiero pasar de Log in a Sign up (y al revés) desde la propia
  tarjeta, viendo que es la misma tarjeta la que cambia de contenido.
- Como visitante, quiero que los botones respondan en el instante en que los
  pulso y que me digan cuándo se está enviando el formulario.
- Como visitante, quiero poder ver la contraseña que escribo para comprobarla.
- Como visitante, quiero entender enseguida si algo salió mal y qué campo
  corregir.
- Como visitante, quiero poder volver al inicio desde la tarjeta.
- Como visitante que pide reducir movimiento o transparencia, quiero una
  versión sin desplazamientos ni desenfoques que funcione igual.

## Reglas
### Disposición
- La tarjeta se muestra **encima de la imagen del cielo**, centrada en la
  primera pantalla, al cargar `/login` o `/signup`.
- La tarjeta incluye un enlace "fintrack" que lleva al inicio (`/`), porque la
  navbar está oculta al cargar.

### Material (tarjeta translúcida)
- La tarjeta es una capa de "vidrio": fondo blanco semitransparente con
  desenfoque del cielo que hay detrás, un borde superior claro (luz sobre el
  material) y una sombra profunda acorde a su tamaño.
- Los textos sobre el vidrio usan colores con buen contraste (mínimo 4,5:1) y
  algo más de peso, no grises claros.

### Selector Log in / Sign up
- Arriba de la tarjeta hay un control segmentado con dos opciones, "Log in" y
  "Sign up", que son enlaces a `/login` y `/signup`.
- La opción activa se marca con una "píldora" que **se desliza** de una opción a
  la otra al cambiar; la tarjeta no desaparece, solo cambia su contenido.
- La altura de la tarjeta se adapta suavemente al formulario más largo (Sign up
  tiene un campo más).
- Las URLs `/login` y `/signup` y el `guestGuard` de la spec 001 se mantienen.

### Respuesta y feedback
- Botones y opciones del selector reaccionan **al presionar** (se hunden
  ligeramente), no al soltar.
- Al enviar, el botón muestra que está trabajando ("Entrando…" /
  "Creando cuenta…") sin cambiar de tamaño, y no se puede enviar dos veces.
- Los errores de campo se muestran **en línea**, bajo el campo, al salir de él
  (no solo al enviar). El campo con error se marca con borde de color de error.
- Si el backend rechaza el login o el registro, el mensaje aparece en la
  tarjeta y la tarjeta hace un pequeño **movimiento lateral** ("no"), como el
  campo de contraseña de iOS.
- Al abrir la página, el cursor queda en el primer campo (correo en Log in,
  nombre en Sign up).

### Contraseña
- El campo contraseña tiene un botón "Mostrar" / "Ocultar" que cambia entre
  texto visible y oculto, accesible con teclado y lector de pantalla.

### Animaciones
- Todas las animaciones son cortas (≤ 300 ms), empiezan desde donde está el
  elemento en ese momento y se pueden interrumpir (cambiar de pestaña a mitad
  de la animación no da saltos).
- Entrada de la tarjeta: "se materializa" (opacidad, escala y desenfoque a la
  vez), no un simple fundido.
- Cambio Log in ↔ Sign up: la píldora se desliza y el contenido hace un fundido
  cruzado corto.
- Error: movimiento lateral corto y amortiguado.

### Accesibilidad
- Con **reducir movimiento**: sin escalas, deslizamientos ni sacudidas; solo
  fundidos cortos de opacidad. El error se sigue mostrando como texto.
- Con **reducir transparencia**: la tarjeta es blanca sólida, sin desenfoque.
- Con **más contraste**: tarjeta sólida con borde definido.
- Todo se puede usar solo con teclado, con foco visible.
- Las validaciones y mensajes de la spec 001 no cambian.

## Criterios de aceptación
- [ ] Al abrir `/login` o `/signup`, la tarjeta se ve encima del cielo sin hacer scroll.
- [ ] La tarjeta es translúcida y deja ver el cielo desenfocado detrás.
- [ ] El selector "Log in / Sign up" cambia de formulario; la píldora se desliza
      y la tarjeta no desaparece.
- [ ] El enlace "fintrack" de la tarjeta lleva al inicio.
- [ ] Los botones reaccionan al presionar; al enviar muestran "Entrando…" o
      "Creando cuenta…" y no se envía dos veces.
- [ ] Los errores de campo aparecen al salir del campo; el error del backend
      aparece en la tarjeta con un movimiento lateral.
- [ ] "Mostrar" / "Ocultar" cambia la visibilidad de la contraseña.
- [ ] Al abrir cada página el foco está en el primer campo.
- [ ] Con reducir movimiento no hay escalas, deslizamientos ni sacudidas.
- [ ] Con reducir transparencia la tarjeta es sólida.
- [ ] Log in y Sign up siguen funcionando igual que en la spec 001 (mismas
      validaciones, mensajes y redirección a `/wallets`).
- [ ] Las pruebas unitarias del frontend pasan, incluidas las nuevas.

## Preguntas abiertas (a confirmar al revisar)
1. **Nombre:** la carpeta se llama `004-logout` como pediste, pero el contenido
   es el rediseño de Log in y Sign up. ¿Lo dejamos así o la renombramos a
   `004-auth-redesign`?
2. **Cielo debajo de la tarjeta:** en `/login` y `/signup` la página sigue
   midiendo 1600px por la imagen del cielo, aunque la tarjeta esté arriba. ¿Se
   deja así o el cielo se reduce a una pantalla en estas dos páginas?
   *Por defecto se deja así.*
3. **Color del botón principal:** *por defecto*, `#0000ff` (`--hover-blue`), el
   mismo del hover de "Log in" y "Sign up" en la navbar. ¿Otro color?
4. **Movimientos de dinero:** sigue pendiente a qué número pasan (ver specs 002 y 003).
