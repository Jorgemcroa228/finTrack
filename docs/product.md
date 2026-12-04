# Producto: finTrack

## Problema
Quiero llevar la contabilidad del dinero de cualquier persona: registrar sus
ingresos y gastos y saber en qué se va su dinero.

## Usuarios
- Varias personas pueden usar el sistema; cada una entra con su propio login
  (correo y contraseña).
- Cada usuario ve y gestiona **solo sus propios datos**. Un usuario nunca puede
  leer ni modificar los movimientos de otro.

## Alcance inicial
| # | Spec | Qué entrega |
|---|------|-------------|
| 000 | Arquitectura | Backend y frontend arrancan, se comunican y el backend usa MySQL. |
| 001 | Login | Navbar, registro, login con JWT, gestión de la cuenta y billeteras con contraseña. |
| 002+ | Movimientos | Registrar, listar, editar y borrar ingresos y gastos (por definir). |

## Fuera de alcance (por ahora)
- Varias monedas.
- Cuentas compartidas entre usuarios.
- Aplicación móvil nativa.
