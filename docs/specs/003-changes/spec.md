# 003 - Changes (navbar y animación con scroll)

Plan: `plan.md`. Tasks: `tasks.md`.

## Objetivo
Seguir puliendo el aspecto de la página con tres cambios:
- un hover más marcado en "Log in" y "Sign up";
- una sombra difuminada debajo de la navbar;
- una animación que avanza con el scroll, hecha con los fotogramas de la
  carpeta `Documents/SCROLL` (una cartera de la que salen billetes volando).

Es un cambio solo de frontend: no toca el backend ni la base de datos.

## Alcance
| Incluye | No incluye |
|---------|------------|
| Colores de hover de "Log in" y "Sign up" | Cambiar "Log out" y los botones de formularios |
| Sombra inferior de la navbar | Cambiar cuándo aparece la navbar (sigue a los 300px, spec 002) |
| Animación de fotogramas con el scroll | Vídeo, sonido o nuevas librerías |

## Historias
### Navbar
- Como visitante, quiero que "Log in" y "Sign up" se vuelvan azul intenso con
  texto blanco al pasar el mouse, para notar claramente que puedo pulsarlos.
- Como visitante, quiero que la navbar se funda con la página mediante una
  sombra suave, para que no parezca un corte brusco.

### Scroll
- Como visitante, quiero que al hacer scroll se vea una animación que avanza y
  retrocede con mi movimiento, para que la página se sienta viva.

## Reglas
- **Hover de "Log in" y "Sign up"**
  - Al pasar el mouse (o al enfocarlos con el teclado) el texto pasa a
    **blanco** y el fondo a **`#0000ff`**.
  - Se mantiene la animación de la spec 002 (línea abajo y relleno que sube);
    solo cambian los colores.
  - Con "reducir movimiento" solo cambian los colores, sin animación.
- **Sombra de la navbar**
  - La navbar tiene un `box-shadow` en la parte de abajo **del mismo color que
    su fondo** (blanco transparente), para crear un difuminado.
  - La sombra solo se ve cuando la navbar está visible.
- **Animación con scroll**
  - Usa los 190 fotogramas `frame-0001.jpg` … `frame-0190.jpg` de
    `Documents/SCROLL`, **sin el fondo verde**: solo se ven la cartera y los
    billetes sobre el cielo.
  - Al bajar, la animación avanza; al subir, retrocede. El fotograma depende
    solo de la posición del scroll, no del tiempo.
  - La cartera va **encima de la imagen del cielo**, centrada, y la animación
    **empieza al cargar la página**: desde el primer scroll ya avanza.
  - La animación dura lo mismo que el cielo; mientras tanto la cartera se queda
    fija en pantalla y al terminar el cielo la página sigue con normalidad.
  - Si un fotograma aún no ha cargado, se muestra el más cercano ya cargado
    (nunca un hueco en blanco).
  - Con "reducir movimiento" se muestra solo el último fotograma, sin animación.
  - La imagen es decorativa: los lectores de pantalla la ignoran.

## Criterios de aceptación
- [ ] Al pasar el mouse sobre "Log in" y "Sign up" el texto es blanco y el fondo
      `#0000ff`.
- [ ] La navbar visible tiene debajo una sombra del color de su fondo que se
      difumina hacia la página.
- [ ] En la página de inicio la cartera aparece encima del cielo desde que
      carga la página; al hacer scroll hacia abajo suelta los billetes
      fotograma a fotograma y al subir la animación retrocede.
- [ ] La cartera y los billetes se ven sin el fondo verde, directamente sobre
      el cielo y sin agujeros en los billetes.
- [ ] La imagen del cielo mide 1600px de alto.
- [ ] Al terminar el cielo termina la animación y la página sigue con su contenido.
- [ ] Con "reducir movimiento" activado no hay animación y se ve el último
      fotograma.
- [ ] Las pruebas unitarias del frontend pasan, incluidas las nuevas.

## Preguntas abiertas (a confirmar al revisar)
1. ~~Dónde va la animación~~ → Resuelto: en la página de inicio, encima de la
   imagen del cielo, empezando al cargar la página.
2. ~~Duración del scroll~~ → Resuelto: dura lo mismo que el cielo (1600px).
3. ~~Peso de las imágenes~~ → Resuelto: al quitar el fondo verde se guardan
   como WebP transparente y los 190 fotogramas pesan unos 13 MB (antes 27,6 MB).
4. **Número de spec:** `docs/product.md` reserva la 002 en adelante para
   movimientos (depositar y retirar), y la 002 y 003 ya son de diseño. ¿Pasan
   los movimientos a la 004?
