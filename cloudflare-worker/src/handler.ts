import { buildEmail } from './email';
import { sendEmail } from './resend';
import type { Env, FetchFn } from './types';
import { parseNotification } from './validate';

/** Requests bigger than this are rejected: the backend sends a few hundred bytes. */
export const MAX_BODY_BYTES = 8 * 1024;

const json = (status: number, body: Record<string, unknown>) =>
  new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });

/** Compares without stopping at the first different character (no timing hint about the secret). */
export function safeEqual(a: string, b: string): boolean {
  const ea = new TextEncoder().encode(a);
  const eb = new TextEncoder().encode(b);
  let diff = ea.length ^ eb.length;
  for (let i = 0; i < Math.max(ea.length, eb.length); i++) {
    diff |= (ea[i] ?? 0) ^ (eb[i] ?? 0);
  }
  return diff === 0;
}

/**
 * POST /notify, called only by the FinTrack backend (spec 005, M5).
 * 202 sent · 400 bad body · 401 wrong secret · 404 other path · 405 other method
 * · 413 body too big · 500 not configured · 502 Resend failed.
 */
export async function handleRequest(request: Request, env: Env, fetchFn: FetchFn = fetch): Promise<Response> {
  const url = new URL(request.url);
  if (url.pathname !== '/notify') return json(404, { error: 'No encontrado' });
  if (request.method !== 'POST') {
    return new Response(JSON.stringify({ error: 'Método no permitido' }), {
      status: 405,
      headers: { 'Content-Type': 'application/json', Allow: 'POST' },
    });
  }
  if (!env.WORKER_SECRET || !env.RESEND_API_KEY || !env.EMAIL_FROM) {
    console.error('Worker sin configurar: faltan WORKER_SECRET, RESEND_API_KEY o EMAIL_FROM');
    return json(500, { error: 'Servicio sin configurar' });
  }

  const auth = request.headers.get('Authorization') ?? '';
  const token = auth.startsWith('Bearer ') ? auth.slice(7) : '';
  if (!safeEqual(token, env.WORKER_SECRET)) return json(401, { error: 'No autorizado' });

  const raw = await request.text();
  if (new TextEncoder().encode(raw).length > MAX_BODY_BYTES) return json(413, { error: 'Cuerpo demasiado grande' });
  let body: unknown;
  try {
    body = JSON.parse(raw);
  } catch {
    return json(400, { error: 'Cuerpo de la petición inválido' });
  }
  const parsed = parseNotification(body);
  if (!parsed.ok) return json(400, { error: parsed.error });

  try {
    const sent = await sendEmail(env, buildEmail(parsed.value), fetchFn);
    if (!sent) {
      console.error(`Resend rechazó el correo ${parsed.value.type}`);
      return json(502, { error: 'No se pudo enviar el correo' });
    }
  } catch (error) {
    console.error(`Resend no respondió (${parsed.value.type}): ${String(error)}`);
    return json(502, { error: 'No se pudo enviar el correo' });
  }
  return json(202, { status: 'sent', type: parsed.value.type });
}
