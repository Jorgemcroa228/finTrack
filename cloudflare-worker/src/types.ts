/** Bindings configured in wrangler.toml (vars) and with `wrangler secret put` (secrets). */
export interface Env {
  /** Resend API key (secret). */
  RESEND_API_KEY: string;
  /** Shared with the backend; sent as `Authorization: Bearer <secret>` (secret). */
  WORKER_SECRET: string;
  /** Sender, e.g. "FinTrack <onboarding@resend.dev>" (var). */
  EMAIL_FROM: string;
}

export interface WelcomeNotification {
  type: 'WELCOME';
  to: string;
  name: string;
}

export interface ExpenseData {
  description: string;
  /** Plain decimal string from the backend, e.g. "120.50". */
  amount: string;
  category: string;
  /** ISO date, YYYY-MM-DD. */
  date: string;
}

export interface NewExpenseNotification {
  type: 'NEW_EXPENSE';
  to: string;
  name: string;
  expense: ExpenseData;
}

export type Notification = WelcomeNotification | NewExpenseNotification;

/** A rendered email, ready for Resend. */
export interface EmailMessage {
  to: string;
  subject: string;
  html: string;
  text: string;
}

export type FetchFn = (input: RequestInfo | URL, init?: RequestInit) => Promise<Response>;
