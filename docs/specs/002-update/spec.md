# 002 - Update (rediseño visual)

Plan: `plan.md`. Tasks: `tasks.md`.

## Objetivo
Renovar el aspecto de la página con tres cambios:
- una navbar que aparece al hacer scroll;
- un nuevo diseño para los botones "Log in" y "Sign up";
- una imagen de cielo en la parte de arriba.

Es un cambio solo de frontend: no toca el backend ni la base de datos.

## Alcance
| Incluye | No incluye |
|---------|------------|
| Comportamiento y color de la navbar | Nuevos endpoints o cambios en la API |
| Diseño de los botones "Log in" y "Sign up" | Cambiar el resto de botones (formularios, "Log out") |
| Imagen de fondo `sky.jpg` | Movimientos de dinero (depositar / retirar) |

## Historias
### Navbar
- Como visitante, quiero que la navbar no tape la parte de arriba de la página y
  que aparezca cuando bajo, para tenerla a mano sin que estorbe.

### Botones
- Como visitante, quiero que "Log in" y "Sign up" tengan el diseño del botón
  "Hover me" de joe-watson-sbf (uiverse.io) pero en azul claro, para que se vean
  más llamativos.

### Fondo
- Como visitante, quiero ver una imagen de cielo en la parte de arriba de la
  página.

## Reglas
- **Navbar**
  - Mientras el scroll esté en los primeros **300px**, la navbar es invisible
    (opacidad 0).
  - Desde **300px** de scroll hacia abajo aparece fija arriba, con fondo
    **blanco transparente**.
  - Al volver a subir por encima de 300px se oculta otra vez.
  - Mientras está oculta no se puede pulsar ni alcanzar con el teclado.
- **Botones "Log in" y "Sign up"**
  - Copian el diseño y el efecto hover del botón "Hover me" de
    https://uiverse.io/profile/joe-watson-sbf.
  - En vez de amarillo usan **azul claro**; el texto se sigue leyendo bien
    (contraste mínimo 4,5:1).
  - Sustituyen al efecto de ola de la spec 001 solo en estos dos botones.
  - Si el sistema pide reducir movimiento, no hay animación: solo cambia el color.
- **Imagen de fondo**
  - `sky.jpg` se muestra solo en la página de inicio (`/`), arriba, con **1600px de alto** y todo el
    ancho de la pantalla.
  - El contenido que quede encima de la imagen se sigue leyendo bien.
- Se mantienen los colores **sky-blue** y **cloud-white** de la spec 001.

## Criterios de aceptación
- [ ] Al cargar la página la navbar no se ve y no se puede pulsar.
- [ ] Al bajar 300px la navbar aparece fija arriba con fondo blanco
      transparente; al subir de nuevo se oculta.
- [ ] "Log in" y "Sign up" tienen el diseño del botón "Hover me" de
      joe-watson-sbf, en azul claro en vez de amarillo.
- [ ] Con "reducir movimiento" activado, los botones no se animan.
- [ ] `sky.jpg` aparece arriba de la página de inicio con 1600px de alto; las demás páginas no lo tienen.
- [ ] Las pruebas unitarias del frontend pasan, incluidas las nuevas de la
      navbar, los botones y la imagen.

## Preguntas abiertas (a confirmar al revisar)
1. **Navbar oculta al cargar:** al empezar invisible, "Log in" y "Sign up" no se
   ven hasta bajar 300px, y en páginas cortas (`/login`, `/signup`) puede que no
   haya scroll suficiente para que aparezca. ¿Es así como lo quieres, o la
   navbar debería verse desde el inicio y solo volverse blanca transparente al
   bajar 300px? *Mientras no se responda, el plan sigue la nota tal cual.*
2. ~~Botón "Hover me"~~ → Resuelto: es el elemento `swift-husky-44` de
   joe-watson-sbf (código tomado del repositorio público `uiverse-io/galaxy`,
   licencia MIT). Al pasar el mouse crece una línea abajo, sube el relleno y el
   texto se oscurece; el amarillo `#ffc506` pasa a `--sky-blue`.
3. ~~`sky.jpg` en todas las páginas o solo en inicio~~ → Resuelto: **solo en la
   página de inicio (`/`)**; el resto de páginas no tiene el cielo.
4. **Número de spec:** `docs/product.md` y la spec 001 reservan la 002 para
   movimientos (depositar y retirar). ¿Pasan los movimientos a la 003?
