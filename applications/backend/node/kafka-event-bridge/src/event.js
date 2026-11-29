import { randomUUID } from 'node:crypto';

export const SUPPORTED_TYPES = new Set([
  'ACCOUNT_BALANCE_CHANGED',
  'TRANSACTION_STATUS_CHANGED',
  'RISK_REVIEW_CREATED',
  'PAYMENT_POSTED'
]);

export function parseBankingEvent(raw, topic) {
  const event = JSON.parse(raw.toString('utf8'));
  if (!event || typeof event !== 'object' || Array.isArray(event)) throw new Error('Event must be a JSON object');
  if (event.eventId !== undefined && (typeof event.eventId !== 'string' || !/^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(event.eventId))) throw new Error('eventId must be a UUID');
  if (!SUPPORTED_TYPES.has(event.eventType)) throw new Error('Unsupported eventType');
  if (typeof event.subject !== 'string' || event.subject.length < 1 || event.subject.length > 200) throw new Error('subject is required');
  if (typeof event.aggregateId !== 'string' || event.aggregateId.length < 1 || event.aggregateId.length > 200) throw new Error('aggregateId is required');
  if (event.occurredAt !== undefined && Number.isNaN(Date.parse(event.occurredAt))) throw new Error('occurredAt must be a date');
  if (!event.data || typeof event.data !== 'object' || Array.isArray(event.data)) throw new Error('data must be an object');
  return {
    eventId: event.eventId ?? randomUUID(),
    eventType: event.eventType,
    subject: event.subject,
    aggregateId: event.aggregateId,
    occurredAt: event.occurredAt ?? new Date().toISOString(),
    data: event.data,
    sourceTopic: topic
  };
}

export function retryDelay(attempt, baseMs = 250, maxMs = 5000) {
  return Math.min(maxMs, baseMs * (2 ** Math.max(0, attempt - 1)));
}
