import test from 'node:test';
import assert from 'node:assert/strict';
import { parseBankingEvent, retryDelay } from '../src/event.js';

const valid = { eventId: '8f14e45f-ea1d-4f2a-8a2c-1b2c3d4e5f60', eventType: 'TRANSACTION_STATUS_CHANGED', subject: 'user-1', aggregateId: 'txn-1', data: { status: 'POSTED' } };

test('parses supported banking event and supplies occurredAt', () => {
  const parsed = parseBankingEvent(Buffer.from(JSON.stringify(valid)), 'banking.transaction.events');
  assert.equal(parsed.eventId, valid.eventId);
  assert.equal(parsed.sourceTopic, 'banking.transaction.events');
  assert.ok(!Number.isNaN(Date.parse(parsed.occurredAt)));
});

test('rejects unsupported event types', () => {
  assert.throws(() => parseBankingEvent(Buffer.from(JSON.stringify({ ...valid, eventType: 'CUSTOMER_PASSWORD_CHANGED' })), 'banking.account.events'), /Unsupported eventType/);
});

test('rejects malformed JSON', () => {
  assert.throws(() => parseBankingEvent(Buffer.from('{bad'), 'banking.account.events'));
});

test('rejects missing aggregate identifier', () => {
  const { aggregateId, ...invalid } = valid;
  assert.throws(() => parseBankingEvent(Buffer.from(JSON.stringify(invalid)), 'banking.account.events'), /aggregateId/);
});

test('uses bounded exponential retry delays', () => {
  assert.equal(retryDelay(1), 250);
  assert.equal(retryDelay(2), 500);
  assert.equal(retryDelay(20), 5000);
});

test('generates a UUID when the optional eventId is absent', () => {
  const { eventId, ...withoutId } = valid;
  const parsed = parseBankingEvent(Buffer.from(JSON.stringify(withoutId)), 'banking.transaction.events');
  assert.match(parsed.eventId, /^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i);
});

test('rejects a non-UUID eventId', () => {
  assert.throws(() => parseBankingEvent(Buffer.from(JSON.stringify({ ...valid, eventId: 'evt-123' })), 'banking.transaction.events'), /eventId must be a UUID/);
});
