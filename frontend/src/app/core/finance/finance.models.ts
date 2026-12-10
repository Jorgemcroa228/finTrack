export type TransactionType = 'INCOME' | 'EXPENSE';

export interface Category {
  id: number;
  name: string;
  type: TransactionType;
}

export interface Transaction {
  id: number;
  description: string;
  amount: number;
  type: TransactionType;
  /** ISO date, YYYY-MM-DD. */
  date: string;
  category: { id: number; name: string };
  /** Wallet the movement was added to (spec 011); null/absent for a plain income or expense. */
  wallet?: { id: number; name: string } | null;
}

export interface TransactionInput {
  type: TransactionType;
  description: string;
  amount: number;
  date: string;
  categoryId: number;
}

export interface CategoryTotal {
  category: string;
  total: number;
}

export interface DashboardSummary {
  totalIncome: number;
  totalExpense: number;
  balance: number;
  recent: Transaction[];
  expensesByCategory: CategoryTotal[];
}

export interface ChatTurn {
  role: 'user' | 'model';
  text: string;
}

export interface ChatResponse {
  answer: string;
  toolsUsed: string[];
}

/** Today as YYYY-MM-DD in the user's time zone. */
export function todayIso(now = new Date()): string {
  const local = new Date(now.getTime() - now.getTimezoneOffset() * 60_000);
  return local.toISOString().slice(0, 10);
}
