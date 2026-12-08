import type { EmailMessage, ExpenseData, Notification } from './types';

const money = new Intl.NumberFormat('es-CO', {
  style: 'currency',
  currency: 'COP',
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
});

/** Same format as the app: "120.50" → "$ 120,50". */
export function formatAmount(amount: string): string {
  return money.format(Number(amount)).replace(/ /g, ' ');
}

/** "2026-12-01" → "1 de diciembre de 2026" (the date is a calendar day, read as UTC). */
export function formatDate(date: string): string {
  return new Intl.DateTimeFormat('es-CO', { day: 'numeric', month: 'long', year: 'numeric', timeZone: 'UTC' }).format(
    new Date(`${date}T00:00:00Z`),
  );
}

/** Every value from the request is escaped before it goes into the HTML. */
export function escapeHtml(value: string): string {
  return value
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

/** Line breaks in a subject could add mail headers; keep it on one line. */
function oneLine(value: string): string {
  return value.replace(/[\r\n]+/g, ' ');
}

function layout(title: string, body: string): string {
  return `<!doctype html>
<html lang="es">
  <body style="margin:0;padding:24px;background:#f8fafc;font-family:Arial,Helvetica,sans-serif;color:#1e293b;">
    <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="max-width:560px;margin:0 auto;background:#ffffff;border-radius:12px;overflow:hidden;">
      <tr><td style="background:#0c4a6e;color:#ffffff;padding:20px 24px;font-size:22px;font-weight:bold;letter-spacing:1px;">FINTRACK</td></tr>
      <tr><td style="padding:24px;">
        <h1 style="margin:0 0 16px;font-size:20px;color:#0c4a6e;">${title}</h1>
        ${body}
      </td></tr>
      <tr><td style="padding:16px 24px;background:#f1f5f9;font-size:12px;color:#475569;">
        Recibes este correo porque tienes una cuenta en FinTrack. Tus datos son solo tuyos.
      </td></tr>
    </table>
  </body>
</html>`;
}

function welcome(to: string, name: string): EmailMessage {
  const safeName = escapeHtml(name);
  return {
    to,
    subject: oneLine(`Bienvenido a FinTrack, ${name}`),
    html: layout(
      `¡Hola, ${safeName}!`,
      `<p style="margin:0 0 12px;line-height:1.5;">Tu cuenta en FinTrack está lista.</p>
        <p style="margin:0 0 12px;line-height:1.5;">Registra tus ingresos y gastos por categoría, consulta tu balance en el dashboard y pregúntale a tu asistente con IA.</p>
        <p style="margin:0;line-height:1.5;"><strong>Pequeños registros, grandes logros.</strong></p>`,
    ),
    text: `¡Hola, ${name}!\n\nTu cuenta en FinTrack está lista.\nRegistra tus ingresos y gastos por categoría, consulta tu balance en el dashboard y pregúntale a tu asistente con IA.\n\nPequeños registros, grandes logros.`,
  };
}

function newExpense(to: string, name: string, expense: ExpenseData): EmailMessage {
  const amount = formatAmount(expense.amount);
  const date = formatDate(expense.date);
  const row = (label: string, value: string) =>
    `<tr><td style="padding:6px 0;color:#475569;">${label}</td><td style="padding:6px 0;text-align:right;font-weight:bold;">${escapeHtml(value)}</td></tr>`;
  return {
    to,
    subject: oneLine(`Nuevo gasto registrado: ${amount} en ${expense.category}`),
    html: layout(
      'Registraste un nuevo gasto',
      `<p style="margin:0 0 16px;line-height:1.5;">Hola, ${escapeHtml(name)}. Este es el gasto que acabas de registrar:</p>
        <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="font-size:15px;">
          ${row('Descripción', expense.description)}
          ${row('Valor', amount)}
          ${row('Categoría', expense.category)}
          ${row('Fecha', date)}
        </table>
        <p style="margin:16px 0 0;line-height:1.5;color:#475569;">Si no fuiste tú, cambia tu contraseña desde tu cuenta.</p>`,
    ),
    text: `Hola, ${name}. Registraste un nuevo gasto:\n\nDescripción: ${expense.description}\nValor: ${amount}\nCategoría: ${expense.category}\nFecha: ${date}\n\nSi no fuiste tú, cambia tu contraseña desde tu cuenta.`,
  };
}

export function buildEmail(notification: Notification): EmailMessage {
  return notification.type === 'WELCOME'
    ? welcome(notification.to, notification.name)
    : newExpense(notification.to, notification.name, notification.expense);
}
