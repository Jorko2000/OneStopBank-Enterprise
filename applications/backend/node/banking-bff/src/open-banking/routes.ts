import { randomUUID } from 'node:crypto';
import type { Express, Request, Response } from 'express';
import { z } from 'zod';
import { InMemoryOpenBankingStore, isConsentUsable, verifyWebhookSignature } from './domain.js';

const store = new InMemoryOpenBankingStore();

// Express 4 exposes route parameters as strings. This normalizer also safely
// handles array-shaped parameters from newer Express type definitions.
function singleRouteParam(value: string | string[] | undefined): string | undefined {
  return Array.isArray(value) ? value[0] : value;
}
const consentInput = z.object({ providerId: z.string().min(2).max(80), scopes: z.array(z.enum(['accounts', 'balances', 'transactions'])).min(1).max(3), expiresInDays: z.number().int().min(1).max(90).default(90) }).strict();
const paymentInput = z.object({ providerId: z.string().min(2).max(80), debtorAccountId: z.string().uuid(), creditorIban: z.string().regex(/^[A-Z]{2}[0-9A-Z]{13,32}$/), amountMinor: z.number().int().positive().max(100_000_000), currency: z.string().regex(/^[A-Z]{3}$/), reference: z.string().max(140).optional() }).strict();

export function registerOpenBankingRoutes(app: Express): void {
  app.post('/api/v1/open-banking/consents', (req: Request, res: Response) => {
    const parsed = consentInput.safeParse(req.body);
    if (!parsed.success) return res.status(400).json({ code: 'INVALID_CONSENT_REQUEST', details: parsed.error.flatten() });
    const now = new Date();
    const consent = { id: randomUUID(), subject: req.user!.subject, providerId: parsed.data.providerId, scopes: parsed.data.scopes, status: 'AWAITING_AUTHORIZATION' as const, createdAt: now.toISOString(), expiresAt: new Date(now.getTime() + parsed.data.expiresInDays * 86400000).toISOString() };
    store.saveConsent(consent);
    return res.status(201).json({ consent, authorization: { mode: 'SANDBOX_PLACEHOLDER', message: 'Redirect to a registered provider authorization endpoint after provider onboarding.' } });
  });
  app.get('/api/v1/open-banking/consents', (req: Request, res: Response) => res.json({ items: store.listConsents(req.user!.subject) }));
  app.post('/api/v1/open-banking/consents/:consentId/revoke', (req: Request, res: Response) => {
    const consentId = singleRouteParam(req.params.consentId);
    if (!consentId) return res.status(404).json({ code: 'CONSENT_NOT_FOUND' });
    const consent = store.getConsent(consentId);
    if (!consent || consent.subject !== req.user!.subject) return res.status(404).json({ code: 'CONSENT_NOT_FOUND' });
    consent.status = 'REVOKED'; consent.revokedAt = new Date().toISOString();
    return res.json({ consentId: consent.id, status: consent.status });
  });
  app.post('/api/v1/open-banking/payments', (req: Request, res: Response) => {
    const key = req.header('idempotency-key');
    if (!key || key.length < 8 || key.length > 128) return res.status(400).json({ code: 'IDEMPOTENCY_KEY_REQUIRED' });
    const parsed = paymentInput.safeParse(req.body);
    if (!parsed.success) return res.status(400).json({ code: 'INVALID_PAYMENT_REQUEST', details: parsed.error.flatten() });
    const payment = { id: randomUUID(), subject: req.user!.subject, ...parsed.data, status: 'PENDING_AUTHORIZATION' as const, idempotencyKey: key, createdAt: new Date().toISOString() };
    const saved = store.savePayment(payment);
    if (saved.replayed) {
      const prior = saved.payment;
      const sameRequest = prior.providerId === payment.providerId && prior.debtorAccountId === payment.debtorAccountId && prior.creditorIban === payment.creditorIban && prior.amountMinor === payment.amountMinor && prior.currency === payment.currency && prior.reference === payment.reference;
      if (!sameRequest) return res.status(409).json({ code: 'IDEMPOTENCY_KEY_REUSED_WITH_DIFFERENT_REQUEST' });
    }
    return res.status(saved.replayed ? 200 : 202).json({ ...saved, execution: 'NOT_CONNECTED_TO_PAYMENT_RAIL' });
  });
  app.get('/api/v1/open-banking/payments/:paymentId', (req: Request, res: Response) => {
    const paymentId = singleRouteParam(req.params.paymentId);
    if (!paymentId) return res.status(404).json({ code: 'PAYMENT_NOT_FOUND' });
    const payment = store.getPayment(paymentId, req.user!.subject);
    return payment ? res.json({ payment }) : res.status(404).json({ code: 'PAYMENT_NOT_FOUND' });
  });
  app.post('/internal/v1/open-banking/provider-webhook', (req: Request, res: Response) => {
    const secret = process.env.OPEN_BANKING_WEBHOOK_SECRET;
    const raw = (req as Request & { rawBody?: Buffer }).rawBody;
    if (!secret || !raw || !verifyWebhookSignature(raw, req.header('x-provider-signature'), secret)) return res.status(401).json({ code: 'INVALID_WEBHOOK_SIGNATURE' });
    return res.status(202).json({ accepted: true, note: 'Signature verified; provider event processing adapter must be configured.' });
  });
}

export { isConsentUsable };
