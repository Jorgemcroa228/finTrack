import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map, tap } from 'rxjs';

import { environment } from '../../environments/environment';
import { AuthResponse, User } from './auth/auth.models';
import { AuthService } from './auth/auth.service';

export interface UpdateMeRequest {
  name?: string;
  email?: string;
  newPassword?: string;
  currentPassword: string;
}

@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  private readonly url = `${environment.apiUrl}/users/me`;

  getMe(): Observable<User> {
    return this.http.get<User>(this.url);
  }

  /** The backend returns a new token because the name travels inside it. */
  updateMe(request: UpdateMeRequest): Observable<User> {
    return this.http.put<AuthResponse>(this.url, request).pipe(
      tap((res) => this.auth.setToken(res.token)),
      map((res) => res.user),
    );
  }

  deleteMe(currentPassword: string): Observable<void> {
    return this.http.delete<void>(this.url, { body: { currentPassword } }).pipe(tap(() => this.auth.logout()));
  }
}
