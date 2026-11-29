import { randomUUID } from 'node:crypto';
const TERMINAL = new Set(['SETTLED', 'CANCELLED', 'REJECTED']);
const ALLOWED = {
  CREATED: new Set(['RESERVED', 'REJECTED', 'CANCELLED']),
  RESERVED: new Set(['DISPATCHED', 'REJECTED', 'CANCELLED']),
  DISPATCHED: new Set(['SETTLED', 'FAILED', 'RECONCILIATION_REQUIRED']),
  FAILED: new Set(['RETRY_QUEUED', 'CANCELLED', 'RECONCILIATION_REQUIRED']),
  RETRY_QUEUED: new Set(['DISPATCHED', 'CANCELLED']),
  RECONCILIATION_REQUIRED: new Set(['SETTLED', 'FAILED', 'CANCELLED']),
  SETTLED: new Set(), CANCELLED: new Set(), REJECTED: new Set()
};

/** In-memory reference repository. Replace with transactional PostgreSQL queries in production. */
export class PaymentOperationsService {
  #payments = new Map();
  #audit = [];
  #clock;
  constructor({ clock = () => new Date() } = {}) { this.#clock = clock; }

  register(payment) {
    if (!payment || typeof payment.paymentId !== 'string' || !payment.paymentId.trim()) throw new Error('paymentId is required');
    if (this.#payments.has(payment.paymentId)) throw new Error('payment already exists');
    const now = this.#clock().toISOString();
    const row = { paymentId: payment.paymentId, status: payment.status ?? 'CREATED', amountMinor: payment.amountMinor,
      currency: payment.currency, createdAt: payment.createdAt ?? now, updatedAt: now,
      attempts: Number.isInteger(payment.attempts) ? payment.attempts : 0, lastError: null, version: 0 };
    if (!ALLOWED[row.status]) throw new Error('unknown payment status');
    this.#payments.set(row.paymentId, row);
    this.#record(row.paymentId, 'PAYMENT_REGISTERED', 'system', { status: row.status });
    return structuredClone(row);
  }

  transition(paymentId, nextStatus, { actor, reason, expectedVersion } = {}) {
    const row = this.#payments.get(paymentId);
    if (!row) throw new Error('payment not found');
    if (!actor || !actor.trim()) throw new Error('actor is required');
    if (expectedVersion !== undefined && expectedVersion !== row.version) throw new Error('version conflict');
    if (!ALLOWED[row.status]?.has(nextStatus)) throw new Error(`invalid payment transition: ${row.status} -> ${nextStatus}`);
    if (['RETRY_QUEUED', 'RECONCILIATION_REQUIRED', 'CANCELLED'].includes(nextStatus) && (!reason || !reason.trim())) throw new Error('reason is required for operational action');
    const previousStatus = row.status;
    row.status = nextStatus; row.updatedAt = this.#clock().toISOString(); row.version += 1;
    if (nextStatus === 'RETRY_QUEUED') row.attempts += 1;
    if (nextStatus === 'FAILED') row.lastError = reason ?? 'unspecified failure';
    this.#record(paymentId, 'PAYMENT_STATUS_CHANGED', actor, { previousStatus, nextStatus, reason: reason ?? null, version: row.version });
    return structuredClone(row);
  }

  get(paymentId) { const row = this.#payments.get(paymentId); return row ? structuredClone(row) : null; }

  list({ status, currency, from, to, limit = 50, offset = 0 } = {}) {
    if (!Number.isInteger(limit) || limit < 1 || limit > 200 || !Number.isInteger(offset) || offset < 0) throw new Error('invalid pagination');
    const rows = [...this.#payments.values()].filter(p => (!status || p.status === status) && (!currency || p.currency === currency)
      && (!from || p.createdAt >= from) && (!to || p.createdAt <= to)).sort((a,b) => b.createdAt.localeCompare(a.createdAt));
    return { total: rows.length, limit, offset, items: rows.slice(offset, offset + limit).map(item => structuredClone(item)) };
  }

  replay(paymentId, { actor, reason, authorized = false } = {}) {
    if (!authorized) throw new Error('manual replay requires explicit operational authorization');
    const row = this.#payments.get(paymentId);
    if (!row) throw new Error('payment not found');
    if (!['FAILED', 'RECONCILIATION_REQUIRED'].includes(row.status)) throw new Error('only failed or reconciliation-required payments can be replayed');
    return this.transition(paymentId, 'RETRY_QUEUED', { actor, reason, expectedVersion: row.version });
  }

  audit({ paymentId, limit = 100 } = {}) {
    if (!Number.isInteger(limit) || limit < 1 || limit > 500) throw new Error('invalid audit limit');
    return this.#audit.filter(e => !paymentId || e.paymentId === paymentId).slice(-limit).map(item => structuredClone(item));
  }

  metrics({ now = this.#clock(), slaMinutes = 15 } = {}) {
    const cutoff = now.getTime() - slaMinutes * 60_000;
    const rows = [...this.#payments.values()];
    const overdue = rows.filter(p => !TERMINAL.has(p.status) && new Date(p.createdAt).getTime() < cutoff).length;
    return { total: rows.length, byStatus: rows.reduce((a,p) => (a[p.status] = (a[p.status] ?? 0) + 1, a), {}),
      overdueNonTerminal: overdue, slaMinutes };
  }

  #record(paymentId, eventType, actor, details) {
    this.#audit.push(Object.freeze({ auditId: randomUUID(), paymentId, eventType, actor,
      occurredAt: this.#clock().toISOString(), details: structuredClone(details) }));
  }
}
