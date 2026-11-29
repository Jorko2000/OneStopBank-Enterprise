import { createHmac, timingSafeEqual } from 'node:crypto';

export type ConsentStatus = 'AWAITING_AUTHORIZATION' | 'AUTHORIZED' | 'REVOKED' | 'EXPIRED';
export interface AccountConsent {
  id: string; subject: string; providerId: string; scopes: Array<'accounts' | 'balances' | 'transactions'>;
  status: ConsentStatus; createdAt: string; expiresAt: string; authorizedAt?: string; revokedAt?: string;
}
export type PaymentStatus = 'RECEIVED' | 'PENDING_AUTHORIZATION' | 'ACCEPTED' | 'REJECTED';
export interface PaymentInitiation {
  id: string; subject: string; providerId: string; debtorAccountId: string; creditorIban: string;
  amountMinor: number; currency: string; reference?: string; status: PaymentStatus; idempotencyKey: string; createdAt: string;
}

export class InMemoryOpenBankingStore {
  private consents = new Map<string, AccountConsent>();
  private payments = new Map<string, PaymentInitiation>();
  private idempotency = new Map<string, string>();
  saveConsent(consent: AccountConsent): void { this.consents.set(consent.id, consent); }
  getConsent(id: string): AccountConsent | undefined { return this.consents.get(id); }
  listConsents(subject: string): AccountConsent[] { return [...this.consents.values()].filter(x => x.subject === subject); }
  savePayment(payment: PaymentInitiation): { payment: PaymentInitiation; replayed: boolean } {
    const key = `${payment.subject}:${payment.idempotencyKey}`;
    const existingId = this.idempotency.get(key);
    if (existingId) return { payment: this.payments.get(existingId)!, replayed: true };
    this.idempotency.set(key, payment.id); this.payments.set(payment.id, payment);
    return { payment, replayed: false };
  }
  getPayment(id: string, subject: string): PaymentInitiation | undefined {
    const payment = this.payments.get(id); return payment?.subject === subject ? payment : undefined;
  }
}

export function verifyWebhookSignature(rawBody: Buffer, signature: string | undefined, secret: string): boolean {
  if (!signature || !/^sha256=[a-f0-9]{64}$/i.test(signature)) return false;
  const expected = Buffer.from(`sha256=${createHmac('sha256', secret).update(rawBody).digest('hex')}`);
  const supplied = Buffer.from(signature);
  return expected.length === supplied.length && timingSafeEqual(expected, supplied);
}

export function isConsentUsable(consent: AccountConsent, now = new Date()): boolean {
  return consent.status === 'AUTHORIZED' && new Date(consent.expiresAt).getTime() > now.getTime();
}
