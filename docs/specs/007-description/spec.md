# 007 - Description (mensaje de la página de inicio y footer)

Plan: `plan.md`. Tasks: `tasks.md`.

## Objetivo
Darle a la página de inicio un mensaje de marca en lugar del texto técnico
actual, y añadir un footer común a todas las páginas que resuma qué es
FinTrack y lleve a sus secciones.

Es un cambio solo de frontend. No cambia el backend ni la API.

## Alcance
| Incluye | No incluye |
|---------|------------|
| Quitar "fintrack" y "API: ok" de debajo del cielo | Cambiar el cielo o la animación de la cartera (specs 002/003) |
| Bloque de mensaje que entra de derecha a izquierda | Más secciones nuevas en la página de inicio |
| Footer en todas las páginas | Páginas legales (términos, privacidad) o redes sociales |

## Historias
- Como visitante, al terminar de ver el cielo y la cartera quiero leer un
  mensaje claro de qué me ofrece FinTrack, en vez de un texto técnico.
- Como visitante o usuario, quiero un footer al final de cada página que me
  recuerde qué es FinTrack y me deje ir a sus secciones.

## Reglas
### Mensaje de la página de inicio
- Se elimina el texto que aparece después de la imagen del cielo: el título
  "fintrack" y "API: ok". La página de inicio deja de llamar a `/api/sunny`.
- En ese mismo espacio, después del cielo, aparece un bloque con:
  - **Título:** "Toma el control de tus finanzas."
  - **Párrafo:** "Pequeños registros, grandes logros."
- El bloque **entra de derecha a izquierda** cuando llega a la pantalla (al
  bajar hasta él): primero el título y, un instante después, el párrafo.
- La animación ocurre una sola vez y es corta (menos de 1 segundo).
- Con **reducir movimiento**, el texto aparece sin desplazarse.
- Diseño:
  - el título es grande, en la fuente de marca (Bebas Neue) y en azul oscuro;
  - el párrafo es más pequeño y en un azul más claro, con buen contraste
    (mínimo 4,5:1 sobre el fondo);
  - una línea de acento corta en azul `#0000d6` separa el título del párrafo;
  - el bloque ocupa buena parte de la pantalla, con aire alrededor;
  - en móvil el título se reduce para que quepa sin cortar palabras.

### Navbar en la página de inicio
- En la página de inicio (`/`) la navbar aparece al bajar **1100px** (en vez de
  los 300px de la spec 002), cuando ya pasó buena parte del cielo. Al volver a
  subir por encima de 1100px se oculta.
- En el resto de páginas sigue apareciendo a los 300px, y en `/login` y
  `/signup` se ve desde arriba (spec 006).

### Footer (todas las páginas)
- Aparece al final de **todas** las páginas: inicio, Log in, Sign up,
  billeteras, cuenta, admin, dashboard, ingresos, gastos y asistente.
- Contenido, según lo construido hasta ahora:
  - **Marca:** "fintrack" y la frase "Sistema de gestión de gastos personales".
  - **Secciones:**
    - sin sesión: Inicio, Log in, Sign up;
    - con sesión: Dashboard, Ingresos, Gastos, Asistente, Billeteras, Cuenta.
  - **Lo que ofrece:** "Registra ingresos y gastos por categoría", "Consulta tu
    balance en el dashboard", "Pregúntale a tu asistente con IA".
  - **Confianza:** "Tus datos son solo tuyos: nadie más puede verlos."
  - **Pie:** "© {año actual} FinTrack".
- Usa los colores de la marca, es legible (contraste ≥ 4,5:1) y se adapta a
  móvil (columnas apiladas).
- En las páginas privadas en móvil, la barra inferior del menú no tapa el footer.

## Criterios de aceptación
- [ ] Debajo del cielo ya no aparecen "fintrack" ni "API: ok", y la página de
      inicio no llama a `/api/sunny`.
- [ ] En su lugar aparecen "Toma el control de tus finanzas." y "Pequeños
      registros, grandes logros.", que entran de derecha a izquierda al llegar a
      la pantalla (título primero, párrafo después).
- [ ] Con "reducir movimiento" el texto aparece sin desplazarse.
- [ ] En la página de inicio la navbar aparece al bajar 1100px; en las demás,
      a los 300px.
- [ ] Todas las páginas tienen el footer con marca, secciones, lo que ofrece,
      el mensaje de confianza y el año actual.
- [ ] Los enlaces del footer cambian según haya o no sesión.
- [ ] En móvil el footer se lee bien y no queda tapado por el menú inferior.
- [ ] Las pruebas unitarias del frontend pasan, incluidas las nuevas.

## Preguntas abiertas (a confirmar al revisar)
1. **Spec 000:** su criterio "la página muestra *API: ok*" servía para comprobar
   que el frontend hablaba con el backend. Al quitarlo, esa comprobación queda
   en el resto de páginas (login, dashboard…). *Recomendado:* aceptarlo y
   dejar `ApiService` / `/api/sunny` sin uso en la página. ¿De acuerdo?
2. **Cuándo entra el texto:** *por defecto*, cuando el bloque llega a la
   pantalla al hacer scroll (está después de 1600px de cielo, así que al
   cargar la página no se ve). ¿O prefieres que entre nada más cargar?
3. **Contenido del footer:** ¿añadimos algo más (correo de contacto, enlace al
   repositorio de GitHub)? *Por defecto*, solo lo listado arriba.
