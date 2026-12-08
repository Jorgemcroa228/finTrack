import { describe, expect, it, vi } from 'vitest';

import { buildEmail, escapeHtml, formatAmount, formatDate } from '../src/email';
import { MAX_BODY_BYTES, handleRequest, safeEqual } from '../src/handler';
import worker from '../src/index';
import { RESEND_URL } from '../src/resend';
import type { Env } from '../src/types';
import { parseNotification } from '../src/validate';

const env: Env = {
  RESEND_API_KEY: 're_test_key',
  WORKER_SECRET: 's3cret-shared-with-backend',
  EMAIL_FROM: 'FinTrack <onboarding@resend.dev>',
};

const welcome = { type: 'WELCOME', to: 'ana@mail.com', name: 'Ana' };
const expense = {
  type: 'NEW_EXPENSE',
  to: 'ana@mail.com',
  name: 'Ana',
  expense: { description: 'Mercado', amount: '120.50', category: 'Alimentación', date: '2026-12-01' },
};

function request(body: unknown, { path = '/notify', method = 'POST', secret = env.WORKER_SECRET } = {}) {
  return new Request(`https://worker.test${path}`, {
    method,
    headers: { 'Content-Type': 'application/json', ...(secret ? { Authorization: `Bearer ${secret}` } : {}) },
    body: method === 'GET' ? undefined : typeof body === 'string' ? body : JSON.stringify(body),
  });
}

/** fetch stand-in for Resend. */
function resendOk() {
  return vi.fn(async () => new Response(JSON.stringify({ id: 'email_123' }), { status: 200 }));
}

describe('POST /notify', () => {
  it('sends the welcome email through Resend and answers 202', async () => {
    const fetchFn = resendOk();

    const response = await handleRequest(request(welcome), env, fetchFn);

    expect(response.status).toBe(202);
    expect(fetchFn).toHaveBeenCalledTimes(1);
    const [url, init] = fetchFn.mock.calls[0] as unknown as [string, RequestInit];
    expect(url).toBe(RESEND_URL);
    expect((init.headers as Record<string, string>).Authorization).toBe('Bearer re_test_key');
    const sent = JSON.parse(init.body as string);
    expect(sent.from).toBe(env.EMAIL_FROM);
    expect(sent.to).toEqual(['ana@mail.com']);
    expect(sent.subject).toBe('Bienvenido a FinTrack, Ana');
    expect(sent.html).toContain('¡Hola, Ana!');
    expect(sent.text).toContain('Tu cuenta en FinTrack está lista.');
  });

  it('sends the new expense email with its data', async () => {
    const fetchFn = resendOk();

    const response = await handleRequest(request(expense), env, fetchFn);

    expect(response.status).toBe(202);
    const sent = JSON.parse((fetchFn.mock.calls[0] as unknown as [string, RequestInit])[1].body as string);
    expect(sent.subject).toBe('Nuevo gasto registrado: $ 120,50 en Alimentación');
    expect(sent.html).toContain('Mercado');
    expect(sent.html).toContain('$ 120,50');
    expect(sent.html).toContain('Alimentación');
    expect(sent.html).toContain('1 de diciembre de 2026');
  });

  it('escapes the data in the HTML and keeps the subject on one line', async () => {
    const fetchFn = resendOk();
    const evil = {
      ...expense,
      name: 'Ana <script>alert(1)</script>',
      expense: { ...expense.expense, description: '<img src=x onerror=alert(1)>', category: 'Comida\r\nBcc: x@y.z' },
    };

    await handleRequest(request(evil), env, fetchFn);

    const sent = JSON.parse((fetchFn.mock.calls[0] as unknown as [string, RequestInit])[1].body as string);
    expect(sent.html).not.toContain('<script>');
    expect(sent.html).not.toContain('<img');
    expect(sent.html).toContain('&lt;img src=x onerror=alert(1)&gt;');
    expect(sent.subject).not.toMatch(/[\r\n]/);
  });

  it('rejects a missing or wrong secret with 401 and sends nothing', async () => {
    const fetchFn = resendOk();

    expect((await handleRequest(request(welcome, { secret: '' }), env, fetchFn)).status).toBe(401);
    expect((await handleRequest(request(welcome, { secret: 'wrong' }), env, fetchFn)).status).toBe(401);
    expect(fetchFn).not.toHaveBeenCalled();
  });

  it('rejects invalid bodies with 400', async () => {
    const fetchFn = resendOk();
    const bad = [
      'not json',
      { ...welcome, type: 'OTHER' },
      { ...welcome, to: 'not-an-email' },
      { ...welcome, name: '' },
      { ...expense, expense: undefined },
      { ...expense, expense: { ...expense.expense, amount: '-5' } },
      { ...expense, expense: { ...expense.expense, amount: '10.555' } },
      { ...expense, expense: { ...expense.expense, date: '01/12/2026' } },
      { ...expense, expense: { ...expense.expense, description: ' ' } },
    ];
    for (const body of bad) {
      const response = await handleRequest(request(body), env, fetchFn);
      expect(response.status, JSON.stringify(body)).toBe(400);
      expect((await response.json()).error).toBeTruthy();
    }
    expect(fetchFn).not.toHaveBeenCalled();
  });

  it('rejects bodies that are too big with 413', async () => {
    const big = { ...welcome, padding: 'x'.repeat(MAX_BODY_BYTES) };

    expect((await handleRequest(request(big), env, resendOk())).status).toBe(413);
  });

  it('answers 404 for other paths and 405 for other methods', async () => {
    expect((await handleRequest(request(welcome, { path: '/' }), env, resendOk())).status).toBe(404);
    const get = await handleRequest(request(null, { method: 'GET' }), env, resendOk());
    expect(get.status).toBe(405);
    expect(get.headers.get('Allow')).toBe('POST');
  });

  it('answers 502 when Resend rejects the email or does not respond', async () => {
    const rejected = vi.fn(async () => new Response('{"message":"invalid"}', { status: 422 }));
    const down = vi.fn(async () => {
      throw new Error('network');
    });

    expect((await handleRequest(request(welcome), env, rejected)).status).toBe(502);
    expect((await handleRequest(request(welcome), env, down)).status).toBe(502);
  });

  it('answers 500 when the worker is not configured', async () => {
    const response = await handleRequest(request(welcome), { ...env, RESEND_API_KEY: '' }, resendOk());

    expect(response.status).toBe(500);
  });
});

describe('entry point', () => {
  it('only exports the default handler (the Workers runtime rejects other exports)', async () => {
    const module = await import('../src/index');

    expect(Object.keys(module)).toEqual(['default']);
    expect(typeof worker.fetch).toBe('function');
  });
});

describe('helpers', () => {
  it('formats amounts and dates like the app', () => {
    expect(formatAmount('1234.5')).toBe('$ 1.234,50');
    expect(formatDate('2026-12-01')).toBe('1 de diciembre de 2026');
  });

  it('escapes HTML special characters', () => {
    expect(escapeHtml(`<a href="x">'&'</a>`)).toBe('&lt;a href=&quot;x&quot;&gt;&#39;&amp;&#39;&lt;/a&gt;');
  });

  it('compares secrets safely', () => {
    expect(safeEqual('abc', 'abc')).toBe(true);
    expect(safeEqual('abc', 'abd')).toBe(false);
    expect(safeEqual('abc', 'abcd')).toBe(false);
    expect(safeEqual('', 'abc')).toBe(false);
  });

  it('parses exactly what the backend sends', () => {
    expect(parseNotification(welcome)).toEqual({ ok: true, value: welcome });
    expect(parseNotification(expense)).toEqual({ ok: true, value: expense });
    expect(buildEmail(expense as never).to).toBe('ana@mail.com');
  });
});
