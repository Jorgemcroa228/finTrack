export type Role = 'USER' | 'ADMIN';

export interface User {
  id: number;
  name: string;
  email: string;
  role: Role;
}

export interface AuthResponse {
  token: string;
  user: User;
}

/** What the navbar and the guards need, read from the JWT. */
export interface SessionUser {
  id: number;
  name: string;
  role: Role;
}
