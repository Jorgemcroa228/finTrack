# 008 - Add Title (título FINTRACK en la página de inicio)

Plan: `plan.md`. Tasks: `tasks.md`.

## Objetivo
Mostrar el nombre de la marca, **FINTRACK**, en la página de inicio, debajo de
la cartera animada, y hacer que la cartera aparezca con un pequeño retraso para
que el título se vea primero.

Es un cambio solo de frontend, en la página de inicio. No cambia el backend.

## Alcance
| Incluye | No incluye |
|---------|------------|
| Título "FINTRACK" debajo de la cartera | Cambiar la animación de scroll de la cartera (spec 003) |
| La cartera aparece 2 segundos después de cargar | Cambiar el cielo, el mensaje de la spec 007 o el footer |
| Fuente Anton para el título | Cambiar la fuente del resto de la web (Bebas Neue, spec 006) |

## Historias
- Como visitante, al abrir la página de inicio quiero ver primero el nombre
  FINTRACK y, un momento después, la cartera, para que la marca sea lo primero
  que recuerde.

## Reglas
### Título
- Texto: **FINTRACK** (en mayúsculas).
- Va **centrado y estático** en la pantalla, **detrás de la cartera**: la
  cartera se dibuja por encima del título (`z-index` mayor) y lo tapa en parte.
  Se queda en pantalla junto a ella mientras se recorre el cielo (spec 003).
  (La primera versión lo ponía debajo de la cartera; el usuario pidió este cambio.)
- Letra **blanca** con la fuente **Anton** (Google Fonts).
- Lleva una **sombra azul oscuro** que lo separa del cielo y hace que el blanco
  se lea sobre el celeste.
- Es el título principal de la página (`<h1>`): lo leen los lectores de
  pantalla aunque la cartera sea decorativa.
- En móvil se reduce para caber en una línea.
- Se ve desde que carga la página (no espera a la cartera).

### Cartera con retraso
- La cartera aparece **2 segundos** después de cargar la página, con un
  fundido corto (aparece suavemente, no de golpe).
- El título no se mueve cuando la cartera aparece (solo cambia la opacidad de
  la cartera).
- Si el usuario hace scroll antes de los 2 segundos, la cartera aparece igual a
  los 2 segundos, ya en el fotograma que corresponde al scroll.
- Con **reducir movimiento** también espera 2 segundos, pero aparece sin fundido.

## Criterios de aceptación
- [ ] La página de inicio muestra "FINTRACK" centrado y estático, en blanco,
      con Anton y sombra azul oscuro, y la cartera se ve por encima de él.
- [ ] El título se ve desde que carga la página y sigue en pantalla con la
      cartera mientras se recorre el cielo.
- [ ] La cartera aparece 2 segundos después de cargar, con un fundido, y el
      título no se mueve cuando aparece.
- [ ] Con "reducir movimiento" la cartera aparece a los 2 segundos sin fundido.
- [ ] "FINTRACK" es el `<h1>` de la página; el mensaje de la spec 007 pasa a ser `<h2>`.
- [ ] Las pruebas unitarias del frontend pasan, incluidas las nuevas.

## Preguntas abiertas (a confirmar al revisar)
1. ~~"Debajo de la billetera"~~ → Resuelto: el título va **detrás** de la
   cartera, centrado y estático; la cartera está por encima con `z-index`.
2. **"Box-shadow" en el título:** `box-shadow` da sombra a una caja, no a las
   letras. *Por defecto* la sombra azul oscuro va **en las letras**
   (`text-shadow`), que es lo que hace legible el blanco sobre el cielo. ¿O
   prefieres el título dentro de una caja con `box-shadow`?
3. **Título y mensaje de la spec 007:** una página debe tener un solo `<h1>`.
   *Por defecto*, "FINTRACK" pasa a ser el `<h1>` y "Toma el control de tus
   finanzas." un `<h2>` (se ve igual). ¿De acuerdo?
