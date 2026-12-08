# 006 - Change Styles (Log in / Sign up en liquid glass y fuente Bebas Neue)

Plan: `plan.md`. Tasks: `tasks.md`.

## Objetivo
Renovar el aspecto de las pantallas de **Log in** y **Sign up** con un estilo
*liquid glass* azul sobre un fondo de red azul abstracta, darles a sus botones
un hover de ola azul intensa y usar la fuente **Bebas Neue** en toda la web.

Es un cambio solo de frontend (estilos y plantillas). No cambia el backend, la
API, las validaciones ni el comportamiento de los formularios (spec 001).

## Alcance
| Incluye | No incluye |
|---------|------------|
| Tarjeta *liquid glass* azul de los formularios de `/login` y `/signup` | Cambiar campos, validaciones o mensajes |
| Imagen de red azul de fondo en `/login` y `/signup` | Fondo en el resto de páginas (ver pregunta 1) |
| Hover de ola `#0000d6` en los botones de esos formularios | Cambiar los botones de la navbar (`.sky-btn`, spec 003) |
| Fuente Bebas Neue en toda la web | Otras fuentes o tamaños fuera de lo necesario para que se lea |

## Historias
- Como visitante, quiero que los formularios de Log in y Sign up se vean como
  un vidrio líquido azul sobre un fondo abstracto, para que la entrada a la app
  se sienta moderna.
- Como visitante, quiero que al pasar el mouse (o enfocar con el teclado) los
  botones de esos formularios se llenen con una ola azul, para saber que puedo
  pulsarlos.
- Como usuario, quiero que toda la web use la misma tipografía, Bebas Neue,
  para que tenga una identidad visual clara.

## Reglas
### Fondo (`/login` y `/signup`)
- El `body` de estas páginas muestra la imagen **"Red azul abstracta sobre
  fondo blanco"** cubriendo toda la ventana (`cover`), fija mientras se hace
  scroll.
- La imagen se optimiza (formato WebP, menos de ~300 KB) para que la página
  cargue rápido.
- Si la imagen no carga, el fondo es blanco (`--cloud-white`).
- Al salir de estas páginas el fondo vuelve a ser el normal.

### Tarjeta *liquid glass* azul
- La caja que contiene cada formulario es un **vidrio líquido azul**:
  - fondo azul translúcido que deja ver la red del fondo, desenfocada;
  - borde claro y un brillo en la parte superior (luz sobre el vidrio);
  - reflejo interior suave y sombra azul que la separa del fondo;
  - esquinas muy redondeadas.
- Los textos y campos dentro de la tarjeta mantienen un contraste mínimo de
  **4,5:1** (texto normal) sobre el vidrio.
- Los campos siguen siendo claros (fondo blanco semitransparente) para que se
  lea lo que se escribe.

### Botones de los formularios
- **Cambio pedido por el usuario:** la ola se quitó (no gustó) y se reemplazó
  por un **barrido**: al pasar el mouse o enfocarlos con el teclado, el color
  **`#0000d6`** entra de izquierda a derecha y **llena todo el botón**; el texto
  pasa a blanco (contraste ≈ 9:1).
- Al quitar el mouse, el color sale por la derecha.
- Con **reducir movimiento**: sin barrido animado, el color cambia al instante.
- Un botón deshabilitado (enviando) no muestra el relleno.
- El resto de botones de la web (`.wave-btn`: billeteras, cuenta, ingresos,
  gastos, "Log out"…) también pierden la ola de la spec 001 y usan el mismo
  barrido, en celeste (`--sky-blue-light`).

### Navbar en `/login` y `/signup`
- En estas dos páginas la navbar **se ve desde el principio**, sin hacer scroll
  (excepción a la regla de la spec 002, que la oculta hasta bajar 300px). En el
  resto de páginas sigue apareciendo al bajar 300px.
- El formulario deja espacio arriba para que la navbar no lo tape.

### Posición y color del formulario (cambio pedido por el usuario)
- El formulario va al **lado derecho** de la ventana (primero se pidió a la
  izquierda y luego se cambió); en móvil ocupa el ancho disponible.
- La caja es un vidrio del **mismo color que el footer** (`#0c4a6e`),
  **transparente**, con un **box-shadow pequeño y de color profundo** (un tono
  más oscuro del azul del footer). Es tan transparente
  como permite que el texto blanco se siga leyendo (contraste ≥ 4,5:1 incluso
  sobre la parte blanca de la imagen): los
  textos y etiquetas son blancos, los campos claros con texto azul oscuro y los
  mensajes de error en rojo claro para que se lean sobre el azul.
- Los botones del formulario y el texto "¿No tienes cuenta? / ¿Ya tienes
  cuenta?" van **centrados**.

### Tamaño y forma de los botones de los formularios
- Los botones de Log in y Sign up son **más pequeños** y **cuadrados con bordes
  redondeados** (radio 10px), en lugar de píldora; no ocupan todo el ancho.

### Fuente Bebas Neue (toda la web)
- Se carga desde **Google Fonts** y se aplica a toda la web.
- Si la fuente no carga, se usa la fuente del sistema (sin texto invisible:
  `font-display: swap`).
- Bebas Neue **solo tiene mayúsculas**: los textos se verán en mayúsculas. Para
  que se lea bien se ajustan tamaño y espaciado de letras donde haga falta
  (párrafos, campos, tablas y cifras).

## Criterios de aceptación
- [ ] `/login` y `/signup` muestran la red azul de fondo en toda la ventana; las
      demás páginas no.
- [ ] La caja de cada formulario es un vidrio líquido azul que deja ver el
      fondo desenfocado, con borde claro y brillo superior.
- [ ] Los textos y campos de la tarjeta se leen bien (contraste ≥ 4,5:1).
- [ ] Al pasar el mouse o enfocar un botón del formulario, un barrido `#0000d6`
      lo llena por completo de izquierda a derecha y el texto se ve blanco; al
      salir, el color sale por la derecha.
- [ ] Ningún botón de la web muestra ya la ola.
- [ ] En `/login` y `/signup` la navbar se ve sin hacer scroll y no tapa el
      formulario; en las demás páginas aparece al bajar 300px.
- [ ] Los botones de Log in y Sign up son pequeños y cuadrados con bordes redondeados.
- [ ] El formulario está a la derecha, en un vidrio del color del footer,
      transparente y con sombra del mismo color,
      con los botones centrados y los textos legibles.
- [ ] Con "reducir movimiento" el botón solo cambia de color, sin animación.
- [ ] Toda la web usa Bebas Neue; si Google Fonts no responde, se ve la fuente
      del sistema.
- [ ] Log in y Sign up funcionan igual que antes (mismas validaciones y mensajes).
- [ ] Las pruebas unitarias del frontend pasan, incluidas las nuevas.

## Preguntas abiertas (a confirmar al revisar)
1. **Dónde va la imagen de fondo:** la nota dice "en todo el body", dentro de
   la sección de Log in y Sign up. *Por defecto*: solo en `/login` y `/signup`.
   ¿O en todas las páginas menos el inicio (que tiene el cielo)?
2. ~~Qué botones llevan el relleno `#0000d6`~~ → Resuelto: solo los de Log in y
   Sign up; el resto usa el mismo barrido en celeste. La ola se eliminó en todos.
3. **Bebas Neue en todo:** es una fuente solo de mayúsculas pensada para
   títulos; en párrafos, campos, cifras y en el chat del asistente cuesta más
   leer. *Recomendado*: Bebas Neue para títulos, menús, etiquetas y botones, y
   la fuente del sistema para campos, párrafos y cifras. *Por defecto* se hace
   como pediste (toda la web) con ajustes de tamaño y espaciado.
4. **Google Fonts:** la fuente se descarga de los servidores de Google, que ven
   la IP de cada visitante. Alternativa sin esa llamada: guardar el archivo de
   la fuente en el proyecto (paquete `@fontsource/bebas-neue`, que sería una
   dependencia nueva). *Por defecto*: Google Fonts, como pediste.
5. **Relación con la spec 004** (rediseño de Log in / Sign up con vidrio
   blanco, sin aprobar): esta spec la **reemplaza** en lo visual. ¿Se descarta
   la 004 o se conserva lo que no choca (mostrar contraseña, estado
   "Entrando…", foco inicial)?

## Cambio: tarjeta "clay" en azul cielo y azul claro (2026-12-08)
A pedido del usuario, los formularios de Log in y Sign up dejan el vidrio azul
oscuro y usan el diseño de la tarjeta `adamgiebl/horrible-rabbit-39` de
uiverse.io (claymorphism), en azul claro y azul cielo:
- Esquinas muy redondeadas (50 px).
- Fondo en degradado de azul muy claro (`#e0f4fc`) a azul claro
  (`--sky-blue-light`) y azul cielo (`--sky-blue`) abajo.
- Sombras internas en la parte de abajo que dan volumen y sombras externas en
  capas, todas en el azul del footer muy transparente.
- Como el fondo ahora es claro, el texto pasa a azul oscuro (`--sky-blue-dark`)
  y los errores a rojo oscuro (`#991b1b`); todo el texto queda ≥ 4,5:1.
- Con "más contraste" del sistema: fondo blanco con borde azul oscuro.
- Posición, tamaño, campos y botones no cambian.

## Cambio: botón "neumorphism" en Log in y Sign up (2026-12-08)
A pedido del usuario, los botones de envío de los formularios de Log in y Sign
up dejan el barrido `#0000d6` y usan el diseño del botón
`adamgiebl/lucky-donkey-6` de uiverse.io (neumorphism):
- Mismo color que la tarjeta (azul claro, `--sky-blue-light`), con una sombra
  azul cielo oscura abajo a la derecha y una casi blanca arriba a la izquierda,
  para que parezca en relieve sobre la tarjeta.
- Texto azul oscuro (`--sky-blue-dark`, unos 7,5:1).
- Al pasar el mouse el borde se vuelve blanco; al pulsar, las sombras se
  achican (el botón "se hunde").
- Foco con teclado: contorno azul oscuro. Mientras envía: semitransparente.
- Los botones Log in / Sign up del navbar no cambian.

## Cambio: botón Log out cuadrado con ola diagonal (2026-12-08)
A pedido del usuario, el botón **Log out** del navbar:
- Es cuadrado con bordes redondeados (10 px), ya no una píldora.
- Color del footer (`--sky-blue-dark`, `#0c4a6e`): borde y texto en reposo, y
  la ola del hover (cambio pedido después; antes era `#0000ff`).
- Al pasar el mouse (o con foco de teclado), una ola del color del footer nace
  en la esquina **inferior derecha** y
  llena el botón hasta la esquina **superior izquierda**; el texto pasa a
  blanco cuando la ola lo alcanza.
- Con "reducir movimiento": sin animación, solo el cambio de color.
- Los demás botones de la web (Guardar, Crear billetera, Enviar…) no cambian.
