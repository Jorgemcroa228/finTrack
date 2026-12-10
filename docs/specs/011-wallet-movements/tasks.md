# Tasks 011 - Wallet Movements

Spec: `spec.md`. Plan: `plan.md`.
Una task a la vez. Marcar con [x] solo cuando sus pruebas pasan.

## Antes de empezar
- [x] T0. Preguntas resueltas (2026-12-08): historial **sí** (últimos 10);
      resto por defecto (sin saldo negativo, contraseña en memoria, textos
      "Agregar dinero" / "Agregar gasto"). Queda abierta: tamaño del
      historial (10 por defecto).

## Backend
- [x] T1. Migración `V6__wallet_transactions.sql` (`wallet_id` en
      transacciones, comprobación de saldos en 0, quitar `wallets.balance`) y
      entidades `Wallet` / `Transaction`.
      Prueba: la suite arranca con Flyway V6; `TransactionRepositoryTest`
      (`walletBalance`).
      Hecho: V6 con "seguro" probado en MySQL (tablas temporales); consultas
      validadas por Hibernate al arrancar (ver plan, "Cambios").
- [x] T2. `WalletService.unlock` con saldo calculado e historial (últimos 10
      y total).
      Prueba: `WalletServiceTest` (saldo calculado, historial ordenado,
      máximo 10, total real) y `TransactionRepositoryTest` (`findTop10…`,
      `countByWalletId`).
      Hecho: `WalletServiceTest` (saldo calculado, historial de 10, total real).
- [x] T3. `WalletService.addMovement` + `POST /api/wallets/{id}/movements`
      (bloqueo, contraseña, categoría, saldo insuficiente, evento de gasto,
      historial actualizado en la respuesta).
      Prueba: `WalletServiceTest` y `WalletControllerTest`.
      Hecho: `WalletServiceTest` (8 casos de movimientos) y `WalletControllerTest`
      (201, validaciones, 400 saldo insuficiente, 401).
- [x] T4. `TransactionService.update` / `delete`: regla de no dejar billeteras
      en negativo; `TransactionResponse.wallet`.
      Prueba: `TransactionServiceTest`.
      Hecho: `TransactionServiceTest` (8 casos de billetera). Backend: 145 pruebas.

## Frontend
- [x] T5. `WalletService.addMovement`, modelo `Transaction.wallet` y
      `WalletDetail.movements` / `totalMovements`.
      Prueba: `wallet.service.spec.ts`.
      Hecho: `wallet.service.spec.ts` (contraseña en el cuerpo, nunca en la URL).
- [x] T6. Página de billeteras: botones, formulario, contraseña en memoria,
      saldo actualizado, mensajes.
      Prueba: `wallets.page.spec.ts`.
      Hecho: `wallets.page.spec.ts` (botones, ingreso, gasto, error, Cancelar).
- [x] T7. Historial en la billetera abierta: filas con signo y color, texto
      vacío, aviso "Mostrando 10 de N" con enlaces, actualización al agregar.
      Prueba: `wallets.page.spec.ts` (historial).
      Hecho: `wallets.page.spec.ts` (filas +/−, vacío, "Mostrando 10 de 12").
- [x] T8. Etiqueta "Billetera: {nombre}" en la lista de Ingresos / Gastos.
      Prueba: spec de `transaction-list`.
      Hecho: `transaction-list.spec.ts` (etiqueta y `showWallet=false`) y
      `transaction-form.spec.ts` (`submitText`, `cancellable`).

## Cierre
- [x] T9. Suites completas: `./mvnw test` y `ng test`.
      Hecho (2026-12-08): backend 145, frontend 134; `ng build` sin errores.
- [x] T10. Verificación manual (criterios 1 a 7 de `spec.md`).
      Pendiente: aplicar V6 a la base `fintrack` (al reiniciar el backend) y
      probar con backend, frontend y Worker locales.
      Hecho (2026-12-08): V6 aplicada a `fintrack`. API de punta a punta 24/24
      (criterios 1–7) y navegador con datos reales (agregar dinero, gasto, saldo
      insuficiente, historial, etiqueta en Gastos).
