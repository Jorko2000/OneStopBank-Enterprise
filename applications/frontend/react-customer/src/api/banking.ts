import { identity } from '../auth/keycloak';
import type { BankAccount } from './accounts';

export interface TransactionHistoryItem {
  transactionId: string;
  reference: string;
  direction: 'DEBIT' | 'CREDIT';
  amountMinor: number;
  currency: string;
  status: string;
  createdAt: string;
  counterpartyAccountId?: string;
}
export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

async function authorizedFetch(url: string, init: RequestInit = {}): Promise<Response> {
  const token = await identity.accessToken();
  if (!token) throw new Error('Your session has expired. Please sign in again.');
  const headers = new Headers(init.headers);
  headers.set('Authorization', `Bearer ${token}`);
  if (init.body) headers.set('Content-Type', 'application/json');
  const response = await fetch(url, { ...init, headers });
  if (response.status === 401) throw new Error('Your session has expired. Please sign in again.');
  if (response.status === 403) throw new Error('You are not authorized to perform this operation.');
  if (!response.ok) {
    const message = await response.text();
    throw new Error(message || `Banking service returned HTTP ${response.status}`);
  }
  return response;
}

export async function getHistory(accountId: string, page = 0): Promise<Page<TransactionHistoryItem>> {
  const response = await authorizedFetch(
    `/api/v1/proxy/accounts/api/v1/accounts/${encodeURIComponent(accountId)}/transactions?page=${page}&size=10`
  );
  return response.json() as Promise<Page<TransactionHistoryItem>>;
}

export async function createTransfer(input: {
  sourceAccountId: string;
  destinationAccountId: string;
  amountMinor: number;
  currency: string;
  reference: string;
}): Promise<{ transactionId: string; status: string; replayed: boolean }> {
  const response = await authorizedFetch('/api/v1/proxy/transactions/api/v1/transactions/transfers', {
    method: 'POST',
    headers: { 'Idempotency-Key': crypto.randomUUID() },
    body: JSON.stringify(input)
  });
  return response.json() as Promise<{ transactionId: string; status: string; replayed: boolean }>;
}
