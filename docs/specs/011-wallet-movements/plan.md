# Plan 011 - Wallet Movements

Spec: `spec.md`. Tasks: `tasks.md`.

## Resumen
1. **Base de datos:** las transacciones pueden pertenecer a una billetera
   (`transactions.wallet_id`, opcional). El saldo se calcula, ya no se guarda.
2. **Backend:** `POST /api/wallets/{id}/movements` crea un ingreso o gasto de
   la billetera tras comprobar su contraseña y el saldo. Las operaciones de
   `/api/transactions` respetan la regla de "nunca en negativo".
3. **Historial:** abrir una billetera (y cada movimiento nuevo) devuelve sus
   últimos 10 movimientos y el total.
4. **Frontend:** botones, formulario e historial en la billetera abierta,
   reutilizando `app-transaction-form` (spec 005).

Sin dependencias nuevas.

## Base de datos (Flyway `V6__wallet_transactions.sql`)
```sql
ALTER TABLE transactions ADD COLUMN wallet_id BIGINT NULL;
ALTER TABLE transactions ADD CONSTRAINT fk_transactions_wallet
    FOREIGN KEY (wallet_id) REFERENCES wallets (id) ON DELETE CASCADE;
CREATE INDEX ix_transactions_wallet ON transactions (wallet_id);
ALTER TABLE wallets DROP COLUMN balance;
```
- `balance` se elimina porque pasa a calcularse. Hoy siempre vale 0 (no hay
  forma de cambiarlo), así que no se pierde información. La migración lo
  comprueba primero y falla si alguna billetera tuviera saldo distinto de 0.
- `ON DELETE CASCADE`: si algún día se borra una billetera, sus movimientos
  se van con ella (hoy no se pueden borrar billeteras).

## Backend
| Archivo | Cambio |
|---------|--------|
| `wallet/Wallet.java` | Sin campo `balance` |
| `wallet/WalletRepository.java` | `findByIdAndUserIdForUpdate` con `@Lock(PESSIMISTIC_WRITE)` |
| `transaction/Transaction.java` | `@ManyToOne Wallet wallet` (opcional) |
| `transaction/TransactionRepository.java` | `walletBalance(walletId)`: `SUM(INCOME) − SUM(EXPENSE)` en una consulta; `findTop10ByWalletIdOrderByTransactionDateDescIdDesc`; `countByWalletId` |
| `wallet/WalletDtos.java` | `WalletMovementRequest(password, type, description, amount, date, categoryId)`; `WalletDetail(id, name, balance, movements, totalMovements)` con saldo calculado y los últimos 10 movimientos (`TransactionResponse`) |
| `wallet/WalletService.java` | `unlock` usa el saldo calculado; nuevo `addMovement` |
| `wallet/WalletController.java` | `POST /{id}/movements` → 201 con `{ wallet: WalletDetail, transaction: TransactionResponse }` (el `WalletDetail` ya trae el historial actualizado) |
| `transaction/TransactionService.java` | Crear lógica común `createFor(userId, request, wallet)`; en `update`/`delete` de una transacción con billetera: bloquear la billetera y rechazar si el saldo quedaría negativo |
| `transaction/TransactionDtos.java` | `TransactionResponse` añade `wallet: { id, name }` o `null` |
| `ApiException` | Reutiliza `badRequest("Saldo insuficiente en la billetera")` |

### `addMovement(userId, walletId, request)` (una transacción de BD)
1. `findByIdAndUserIdForUpdate` → 404 si no es del usuario. Bloquea la fila.
2. Contraseña con `encoder.matches` → 403 si no coincide.
3. Valida la categoría del tipo correcto (400 si no) reutilizando la lógica de
   `TransactionService`.
4. Si es gasto: `walletBalance − amount < 0` → 400 "Saldo insuficiente…".
5. Guarda la transacción con `wallet`; si es gasto publica
   `ExpenseCreatedEvent` (correo, spec 005).
6. Devuelve el nuevo saldo, el historial actualizado y la transacción.

### Historial
- `WALLET_HISTORY_SIZE = 10`. `WalletDetail.from(wallet, balance, movements,
  total)` lo arma `WalletService` en `unlock` y en `addMovement`.
- Orden: fecha descendente y, a igual fecha, `id` descendente (el último
  registrado primero).
- No hay endpoint `GET` aparte: el historial va protegido por la contraseña,
  igual que el saldo, y viaja en las mismas respuestas `POST`.
- Si un movimiento se edita o borra desde Ingresos / Gastos, el historial se
  ve actualizado la próxima vez que se abra la billetera.

### Editar o borrar desde `/api/transactions`
Si la transacción tiene billetera: bloquea la billetera, calcula el saldo que
quedaría con el cambio y rechaza con 400 si es negativo. Cambiar el tipo no
está permitido hoy (spec 005), así que solo cambian monto y fecha.

## Frontend
| Archivo | Cambio |
|---------|--------|
| `core/wallet.service.ts` | `addMovement(id, password, movement)` |
| `core/finance/finance.models.ts` | `Transaction.wallet?: { id, name } \| null` |
| `pages/wallets/wallets.page.ts` | Guarda en memoria la contraseña de cada billetera abierta (`Map`, se pierde al salir); señal `movementForm: { walletId, type } \| null`; `addMovement()` actualiza el saldo y muestra el mensaje |
| `pages/wallets/wallets.page.html` | Botones **Agregar dinero** / **Agregar gasto** bajo el saldo; `<app-transaction-form>` con el tipo y "Cancelar"; mensaje `role="status"`; sección **Historial** (`<ul>` con fecha, descripción, categoría y monto con signo; aviso "Mostrando 10 de N" con enlaces a `/incomes` y `/expenses`; texto vacío) |
| `pages/wallets/wallets.page.css` | Espaciado de botones, formulario e historial; ingresos `#15803d` y gastos `var(--danger)` (contraste ≥ 4,5:1 sobre blanco) |
| `core/wallet.service.ts` (modelo) | `WalletDetail` añade `movements: Transaction[]` y `totalMovements: number` |
| `shared/transaction-list.ts` | Etiqueta "Billetera: {nombre}" si la transacción tiene billetera |

- `app-transaction-form` ya recibe el tipo, valida y emite el envío y la
  cancelación; se reutiliza tal cual (se pasa `submitLabel`).
- Botones con la clase `wave-btn`, como el resto de la página.

## Pruebas
Backend (`./mvnw test`):
- `WalletServiceTest`:
  - Agregar dinero suma al saldo; gasto resta.
  - Gasto mayor que el saldo → 400 y no se guarda.
  - Contraseña incorrecta → 403; billetera de otro usuario → 404.
  - Categoría del tipo equivocado → 400.
  - El gasto publica `ExpenseCreatedEvent`; el ingreso no.
  - `unlock` devuelve el saldo calculado y el historial: máximo 10, del más
    reciente al más antiguo, y el total real (p. ej. 12).
  - `addMovement` devuelve el historial con el movimiento nuevo primero.
- `TransactionServiceTest`:
  - Borrar un ingreso de billetera que la dejaría negativa → 400; si no, se
    borra y el saldo baja.
  - Subir el monto de un gasto de billetera por encima del saldo → 400.
  - Transacciones sin billetera: sin cambios (pruebas actuales).
- `WalletControllerTest` (MockMvc): `POST /movements` 201 con saldo; 400 por
  validación; 401 sin token.
- `TransactionRepositoryTest`: `walletBalance` con ingresos y gastos; 0 sin
  movimientos; `findTop10…` ordena por fecha y `id` y no mezcla billeteras;
  `countByWalletId`.
- Migración: la suite arranca con Flyway V6 sobre la base de pruebas.

Frontend (`ng test`):
- `wallets.page.spec.ts`:
  - Con la billetera cerrada no hay botones de movimientos.
  - Abierta: muestra **Agregar dinero** y **Agregar gasto**.
  - "Agregar dinero" abre el formulario de ingreso; envía `type: 'INCOME'` con
    la contraseña guardada; actualiza el saldo y muestra "Dinero agregado".
  - "Agregar gasto" igual con `EXPENSE` y "Gasto registrado".
  - Error 400 (saldo insuficiente) → mensaje y formulario abierto.
  - Cancelar cierra el formulario sin llamar a la API.
  - Historial: muestra las filas con `+` / `−`; texto vacío sin movimientos;
    aviso "Mostrando 10 de 12" con enlaces cuando hay más; al agregar un
    movimiento, la lista se reemplaza por la que devuelve la API (nuevo
    primero).
  - Con la billetera cerrada no se muestra el historial.
- `wallet.service.spec.ts`: `POST /api/wallets/{id}/movements` con el cuerpo
  correcto.
- `transaction-list` spec: muestra "Billetera: {nombre}" solo si tiene.

Manual: criterios de aceptación 1 a 7 de `spec.md` con backend, frontend y
Worker locales.

## Cambios durante la implementación (2026-12-08)
- **Sin pruebas de repositorio contra una base real:** el backend no tiene
  infraestructura para eso (todas las pruebas usan mocks) y agregarla (H2,
  Testcontainers) sería una dependencia nueva. En su lugar:
  - El "seguro" de V6 se probó en MySQL real con tablas temporales: pasa con
    todos los saldos en 0 y se detiene (`ck_v6_all_zero`) si alguno no lo es.
  - La base `fintrack` del usuario está en V5 y todas sus billeteras tienen
    saldo 0, así que V6 se aplicará al arrancar el backend.
  - Las consultas nuevas (`sumByWallet`, `findByWalletId…`, `countByWalletId`,
    el bloqueo) se validaron arrancando el backend nuevo contra MySQL sin
    migraciones (`spring.flyway.enabled=false`, `ddl-auto=none`): Hibernate
    las acepta al iniciar.
  - Falta la prueba de extremo a extremo con V6 aplicada (T10).
- El historial reutiliza `app-transaction-list` con `actions=false` y el nuevo
  `showWallet=false`; el formulario reutiliza `app-transaction-form` con los
  nuevos `submitText` y `cancellable`.
- El saldo de la billetera usa `MoneyPipe` (`$ 500.000,00`) en lugar del
  formato anterior (`$ 500,000.00`), como el resto de la web.
- La consulta del historial es `findByWalletIdOrderByTransactionDateDescIdDesc`
  con `PageRequest.of(0, 10)`.

## Riesgos
- **Eliminar `wallets.balance`:** irreversible; por eso la migración comprueba
  antes que todos los saldos sean 0.
- **Contraseña en memoria:** solo mientras la página está abierta; se borra al
  salir. Es la misma que el usuario acaba de escribir.
- **Consistencia:** el saldo calculado con bloqueo evita descuadres y
  sobregiros por operaciones simultáneas.
