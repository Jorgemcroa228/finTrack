import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, map, tap } from 'rxjs';

import { environment } from '../../../environments/environment';
import { AuthResponse, SessionUser, User } from './auth.models';

export const TOKEN_KEY = 'fintrack_token';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly token = signal<string | null>(localStorage.getItem(TOKEN_KEY));

  readonly currentUser = computed(() => decodeSession(this.token()));
  readonly isLoggedIn = computed(() => this.currentUser() !== null);
  readonly isAdmin = computed(() => this.currentUser()?.role === 'ADMIN');

  /** The stored token, or null if there is none or it has expired. */
  getToken(): string | null {
    const token = this.token();
    if (token && !decodeSession(token)) {
      this.logout();
      return null;
    }
    return token;
  }

  login(email: string, password: string): Observable<User> {
    return this.http
      .post<AuthResponse>(`${environment.apiUrl}/auth/login`, { email, password })
      .pipe(tap((res) => this.setToken(res.token)), map((res) => res.user));
  }

  register(name: string, email: string, password: string): Observable<User> {
    return this.http
      .post<AuthResponse>(`${environment.apiUrl}/auth/register`, { name, email, password })
      .pipe(tap((res) => this.setToken(res.token)), map((res) => res.user));
  }

  setToken(token: string): void {
    localStorage.setItem(TOKEN_KEY, token);
    this.token.set(token);
  }

  logout(): void {
    localStorage.removeItem(TOKEN_KEY);
    this.token.set(null);
  }
}

/** Reads the JWT payload. Returns null if the token is missing, malformed or expired. */
export function decodeSession(token: string | null, now = Date.now()): SessionUser | null {
  if (!token) {
    return null;
  }
  try {
    const payload = JSON.parse(base64UrlDecode(token.split('.')[1]));
    if (typeof payload.exp !== 'number' || payload.exp * 1000 <= now) {
      return null;
    }
    return { id: Number(payload.sub), name: payload.name, role: payload.role };
  } catch {
    return null;
  }
}

function base64UrlDecode(value: string): string {
  const base64 = value.replace(/-/g, '+').replace(/_/g, '/');
  const padded = base64 + '='.repeat((4 - (base64.length % 4)) % 4);
  const bytes = Uint8Array.from(atob(padded), (char) => char.charCodeAt(0));
  return new TextDecoder().decode(bytes);
}
