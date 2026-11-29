import { describe, expect, it } from 'vitest';
import { createHmac } from 'node:crypto';
import { InMemoryOpenBankingStore, isConsentUsable, verifyWebhookSignature } from '../../src/open-banking/domain.js';

describe('Open Banking domain safeguards', () => {
  it('deduplicates payment initiation by subject and idempotency key', () => {
    const store = new InMemoryOpenBankingStore();
    const base = { id: 'p1', subject: 'customer-1', providerId: 'sandbox-bank', debtorAccountId: 'a', creditorIban: 'GB82WEST12345698765432', amountMinor: 1000, currency: 'EUR', status: 'PENDING_AUTHORIZATION' as const, idempotencyKey: 'request-123', createdAt: new Date().toISOString() };
    expect(store.savePayment(base).replayed).toBe(false);
    expect(store.savePayment({ ...base, id: 'p2' })).toMatchObject({ replayed: true, payment: { id: 'p1' } });
  });
  it('only treats authorized, unexpired consents as usable', () => {
    const consent = { id: 'c1', subject: 'u1', providerId: 'bank', scopes: ['accounts'] as Array<'accounts'>, status: 'AUTHORIZED' as const, createdAt: new Date().toISOString(), expiresAt: new Date(Date.now() + 60_000).toISOString() };
    expect(isConsentUsable(consent)).toBe(true);
    expect(isConsentUsable({ ...consent, status: 'REVOKED' })).toBe(false);
  });
  it('verifies provider webhook HMAC signatures and rejects tampering', () => {
    const body = Buffer.from('{"eventId":"evt-1"}'); const secret = 'test-secret';
    const signature = `sha256=${createHmac('sha256', secret).update(body).digest('hex')}`;
    expect(verifyWebhookSignature(body, signature, secret)).toBe(true);
    expect(verifyWebhookSignature(Buffer.from('tampered'), signature, secret)).toBe(false);
    expect(verifyWebhookSignature(body, undefined, secret)).toBe(false);
  });
});
