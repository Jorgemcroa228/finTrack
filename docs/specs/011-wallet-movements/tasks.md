# Tasks 011 - Wallet Movements

Spec: `spec.md`. Plan: `plan.md`.
Una task a la vez. Marcar con [x] solo cuando sus pruebas pasan.

## Antes de empezar
- [x] T0. Preguntas resueltas (2026-12-08): historial **sí** (últimos 10);
      resto por defecto (sin saldo negativo, contraseña en memoria, textos
      "Agregar dinero" / "Agregar gasto"). Queda abierta: tamaño del
      historial (10 por defecto).

## Backend
- [ ] T1. Migración `V6__wallet_transactions.sql` (`wallet_id` en
      transacciones, comprobación de saldos en 0, quitar `wallets.balance`) y
      entidades `Wallet` / `Transaction`.
      Prueba: la suite arranca con Flyway V6; `TransactionRepositoryTest`
      (`walletBalance`).
- [ ] T2. `WalletService.unlock` con saldo calculado e historial (últimos 10
      y total).
      Prueba: `WalletServiceTest` (saldo calculado, historial ordenado,
      máximo 10, total real) y `TransactionRepositoryTest` (`findTop10…`,
      `countByWalletId`).
- [ ] T3. `WalletService.addMovement` + `POST /api/wallets/{id}/movements`
      (bloqueo, contraseña, categoría, saldo insuficiente, evento de gasto,
      historial actualizado en la respuesta).
      Prueba: `WalletServiceTest` y `WalletControllerTest`.
- [ ] T4. `TransactionService.update` / `delete`: regla de no dejar billeteras
      en negativo; `TransactionResponse.wallet`.
      Prueba: `TransactionServiceTest`.

## Frontend
- [ ] T5. `WalletService.addMovement`, modelo `Transaction.wallet` y
      `WalletDetail.movements` / `totalMovements`.
      Prueba: `wallet.service.spec.ts`.
- [ ] T6. Página de billeteras: botones, formulario, contraseña en memoria,
      saldo actualizado, mensajes.
      Prueba: `wallets.page.spec.ts`.
- [ ] T7. Historial en la billetera abierta: filas con signo y color, texto
      vacío, aviso "Mostrando 10 de N" con enlaces, actualización al agregar.
      Prueba: `wallets.page.spec.ts` (historial).
- [ ] T8. Etiqueta "Billetera: {nombre}" en la lista de Ingresos / Gastos.
      Prueba: spec de `transaction-list`.

## Cierre
- [ ] T9. Suites completas: `./mvnw test` y `ng test`.
- [ ] T10. Verificación manual (criterios 1 a 7 de `spec.md`).
