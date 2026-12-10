# 011 - Wallet Movements (agregar dinero, gastos e historial de una billetera)

Plan: `plan.md`. Tasks: `tasks.md`.

## Objetivo
Que cada billetera tenga los apartados **Agregar dinero** y **Agregar gasto**,
para que su saldo deje de estar siempre en `$ 0,00`, y un **historial** con
sus últimos movimientos.

Hoy (spec 001) una billetera tiene nombre, contraseña y un saldo que solo se ve
al abrirla con su contraseña, pero no hay forma de cambiar ese saldo.

## Alcance
| Incluye | No incluye |
|---------|------------|
| Agregar dinero a una billetera abierta | Transferencias entre billeteras |
| Agregar un gasto a una billetera abierta | Editar o borrar billeteras |
| Saldo actualizado al instante | Paginar o filtrar el historial (está en Ingresos / Gastos) |
| Historial con los últimos movimientos de la billetera | |
| Esos movimientos cuentan como ingresos y gastos de FinTrack (spec 005) | Cambiar el diseño del resto de la página |

## Historias
- Como usuario, al abrir una billetera quiero **agregar dinero** (por ejemplo,
  mi salario) y ver el nuevo saldo.
- Como usuario, quiero **registrar un gasto** pagado con esa billetera y que
  el saldo baje.
- Como usuario, al abrir una billetera quiero ver sus **últimos movimientos**
  para saber de dónde sale su saldo.
- Como usuario, quiero que esos movimientos aparezcan también en Ingresos,
  Gastos, el Dashboard y el asistente, sin registrarlos dos veces.

## Reglas
### Dónde aparecen
- Solo en una billetera **abierta** (después de poner su contraseña). Debajo
  del saldo hay dos botones: **Agregar dinero** y **Agregar gasto**.
- Cada botón abre un formulario dentro de la tarjeta de esa billetera. Solo
  uno abierto a la vez. Tiene botón **Cancelar**.

### Formulario
Los mismos campos y validaciones que Ingresos / Gastos (spec 005):
- **Descripción:** obligatoria, máximo 255 caracteres.
- **Monto:** mayor que 0, máximo 13 enteros y 2 decimales.
- **Categoría:** de ingreso para "Agregar dinero" (Salario, Negocios, Otros
  ingresos) y de gasto para "Agregar gasto" (Alimentación, Transporte…).
- **Fecha:** por defecto hoy; no puede ser futura.

### Un solo registro, en dos lugares
- **Agregar dinero** crea un **ingreso** de FinTrack asociado a la billetera;
  **Agregar gasto** crea un **gasto** asociado a la billetera.
- El **saldo de la billetera = ingresos − gastos asociados a ella.** Se calcula
  siempre a partir de esos movimientos, así nunca se descuadra.
- Los movimientos aparecen en **Ingresos**, **Gastos**, el **Dashboard** y el
  **asistente**, con la etiqueta de su billetera.
- Si se edita o borra uno de esos movimientos desde Ingresos o Gastos, el
  saldo de la billetera cambia en consecuencia.
- Al registrar un gasto se envía el correo de "Nuevo gasto" (spec 005), igual
  que con cualquier gasto.
- Los ingresos y gastos que no se registran desde una billetera siguen
  funcionando igual (sin billetera).

### Historial de la billetera
- Al abrir una billetera, debajo de los botones aparece **Historial** con sus
  **últimos 10 movimientos**, del más reciente al más antiguo.
- Cada fila: fecha, descripción, categoría y monto. Los ingresos en verde con
  `+` y los gastos en rojo con `−` (el signo también, no solo el color).
- Si hay más de 10, una línea final: "Mostrando 10 de N movimientos. Ver todos
  en Ingresos y Gastos", con enlaces a esas páginas.
- Sin movimientos: "Esta billetera todavía no tiene movimientos."
- Se actualiza al instante al agregar dinero o un gasto.
- Solo se ve con la billetera abierta (está protegido por su contraseña, como
  el saldo).

### Saldo insuficiente
- Una billetera **no puede quedar en negativo.** Si el gasto es mayor que el
  saldo, no se guarda y se muestra: "Saldo insuficiente en la billetera".
- Lo mismo al editar o borrar desde Ingresos / Gastos: si el cambio dejaría la
  billetera en negativo (por ejemplo, borrar el ingreso con el que se pagó un
  gasto), se rechaza con ese mensaje.
- Dos gastos simultáneos no pueden saltarse esta regla (el servidor bloquea la
  billetera mientras guarda).

### Seguridad
- Cada operación pide de nuevo la **contraseña de la billetera** (el servidor
  no recuerda que se abrió). La página la guarda **solo en memoria** mientras
  la billetera está abierta; no se guarda en el navegador ni se envía en la
  URL.
- La billetera de otro usuario responde **404**, como hoy.
- Contraseña incorrecta → **403** "Contraseña de la billetera incorrecta".

### Después de guardar
- El formulario se cierra, el saldo y el historial se actualizan y aparece un
  mensaje breve:
  "Dinero agregado" o "Gasto registrado" (leído por lectores de pantalla).
- Si falla, el formulario sigue abierto con los datos y el error.

## Criterios de aceptación
1. Abro una billetera en `$ 0,00`, agrego `$ 500.000` → el saldo pasa a
   `$ 500.000,00` y el ingreso aparece en Ingresos con la billetera.
2. Agrego un gasto de `$ 120.000` → saldo `$ 380.000,00`; el gasto aparece en
   Gastos y llega el correo de nuevo gasto.
3. Un gasto de `$ 1.000.000` con saldo `$ 380.000` se rechaza con "Saldo
   insuficiente en la billetera" y no se guarda nada.
4. Borrar desde Ingresos el ingreso de `$ 500.000` se rechaza (dejaría la
   billetera en `-$ 120.000`); borrar primero el gasto y luego el ingreso sí
   funciona y el saldo vuelve a `$ 0,00`.
5. Con la contraseña equivocada no se guarda nada (403).
6. Otro usuario no puede agregar movimientos a mi billetera (404).
7. Al abrir la billetera veo su historial (los 2 movimientos de arriba, el
   gasto primero si es más reciente); al agregar otro, aparece arriba sin
   recargar. Con 12 movimientos se ven 10 y el aviso "Mostrando 10 de 12".
8. Pruebas unitarias en verde en backend y frontend.

## Decisiones (2026-12-08)
1. **Saldo negativo:** no se permite (opción por defecto).
2. **Contraseña:** se pide al abrir y la página la recuerda en memoria mientras
   la billetera está abierta (opción por defecto).
3. **Historial:** **sí** se muestra dentro de la billetera (pedido por el
   usuario): últimos 10 movimientos.
4. **Textos:** "Agregar dinero" y "Agregar gasto" (opción por defecto).

## Preguntas abiertas
1. **Cuántos movimientos en el historial:** 10 por defecto. ¿Prefieres otro
   número?
