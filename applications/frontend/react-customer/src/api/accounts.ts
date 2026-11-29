import { identity } from '../auth/keycloak';

export interface BankAccount {
  accountId: string;
  customerId: string;
  currency: string;
  balanceMinor: number;
  status: string;
}

export async function getMyAccounts(): Promise<BankAccount[]> {
  const token = await identity.accessToken();
  if (!token) throw new Error('You must sign in before loading accounts.');
  const response = await fetch('/api/v1/proxy/accounts/api/v1/accounts/me', {
    headers: { Authorization: `Bearer ${token}` }
  });
  if (!response.ok) throw new Error(`Account service returned HTTP ${response.status}`);
  return response.json() as Promise<BankAccount[]>;
}
