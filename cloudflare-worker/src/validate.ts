import type { Notification } from './types';

const EMAIL = /^[^\s@<>"]{1,64}@[^\s@<>"]{1,190}\.[^\s@<>"]{2,}$/;
const AMOUNT = /^\d{1,13}(\.\d{1,2})?$/;
const DATE = /^\d{4}-\d{2}-\d{2}$/;

function text(value: unknown, max: number): string | null {
  if (typeof value !== 'string') return null;
  const trimmed = value.trim();
  return trimmed.length > 0 && trimmed.length <= max ? trimmed : null;
}

/**
 * Checks the body sent by the backend. Returns the notification, or an error
 * message for a 400 response. Limits match the backend (spec 001/005).
 */
export function parseNotification(body: unknown): { ok: true; value: Notification } | { ok: false; error: string } {
  if (typeof body !== 'object' || body === null) return { ok: false, error: 'Cuerpo inválido' };
  const data = body as Record<string, unknown>;

  const to = text(data.to, 255);
  if (!to || !EMAIL.test(to)) return { ok: false, error: 'to: correo inválido' };
  const name = text(data.name, 100);
  if (!name) return { ok: false, error: 'name: obligatorio (máximo 100 caracteres)' };

  if (data.type === 'WELCOME') {
    return { ok: true, value: { type: 'WELCOME', to, name } };
  }

  if (data.type === 'NEW_EXPENSE') {
    const expense = data.expense as Record<string, unknown> | undefined;
    if (typeof expense !== 'object' || expense === null) return { ok: false, error: 'expense: obligatorio' };
    const description = text(expense.description, 255);
    const amount = text(expense.amount, 20);
    const category = text(expense.category, 50);
    const date = text(expense.date, 10);
    if (!description) return { ok: false, error: 'expense.description: obligatorio' };
    if (!amount || !AMOUNT.test(amount)) return { ok: false, error: 'expense.amount: valor inválido' };
    if (!category) return { ok: false, error: 'expense.category: obligatorio' };
    if (!date || !DATE.test(date) || Number.isNaN(Date.parse(date))) return { ok: false, error: 'expense.date: fecha inválida' };
    return { ok: true, value: { type: 'NEW_EXPENSE', to, name, expense: { description, amount, category, date } } };
  }

  return { ok: false, error: 'type: debe ser WELCOME o NEW_EXPENSE' };
}
