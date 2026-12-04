import { Role } from '../app/core/auth/auth.models';

export const API = 'http://localhost:3000/api';

function base64Url(value: unknown): string {
  const bytes = new TextEncoder().encode(JSON.stringify(value));
  const binary = String.fromCharCode(...bytes);
  return btoa(binary).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

/** Unsigned JWT-shaped token: the frontend only reads the payload. */
export function makeToken(payload: Record<string, unknown>): string {
  return `${base64Url({ alg: 'HS256' })}.${base64Url(payload)}.signature`;
}

export function sessionToken(role: Role = 'USER', name = 'Ana', minutesLeft = 60): string {
  return makeToken({ sub: '1', name, role, exp: Math.floor(Date.now() / 1000) + minutesLeft * 60 });
}

export function typeInto(root: HTMLElement, selector: string, value: string): void {
  const input = root.querySelector(selector) as HTMLInputElement | HTMLSelectElement | null;
  if (!input) {
    throw new Error(`No element for ${selector}`);
  }
  input.value = value;
  input.dispatchEvent(new Event(input instanceof HTMLSelectElement ? 'change' : 'input'));
}

export function submitForm(root: HTMLElement, selector = 'form'): void {
  const form = root.querySelector(selector);
  if (!form) {
    throw new Error(`No form for ${selector}`);
  }
  form.dispatchEvent(new Event('submit'));
}

export function clickButton(root: HTMLElement, text: string): void {
  const button = Array.from(root.querySelectorAll('button')).find((b) => b.textContent?.trim() === text);
  if (!button) {
    throw new Error(`No button "${text}"`);
  }
  button.click();
}
