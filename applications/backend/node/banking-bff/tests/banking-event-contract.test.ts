import { describe, expect, it } from 'vitest';
import Ajv from 'ajv';
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

const schemaPath = resolve(process.cwd(), '../../../shared/events/banking-event.schema.json');
const schema = JSON.parse(readFileSync(schemaPath, 'utf8'));
const ajv = new Ajv({ allErrors: true, strict: false });
const validate = ajv.compile(schema);
const validEvent = {
  eventId: '7e6c2e6e-9d4e-4c67-9bb1-9eecb5df8d12',
  eventType: 'TRANSACTION_STATUS_CHANGED', subject: 'customer-123',
  aggregateId: 'txn-123', occurredAt: '2026-11-29T10:00:00.000Z',
  data: { status: 'POSTED' }
};

describe('shared banking event contract', () => {
  it('accepts a valid transaction event', () => {
    expect(validate(validEvent)).toBe(true);
  });
  it('rejects unknown event types', () => {
    expect(validate({ ...validEvent, eventType: 'UNKNOWN_EVENT' })).toBe(false);
  });
  it('rejects events without a subject', () => {
    const { subject: _subject, ...withoutSubject } = validEvent;
    expect(validate(withoutSubject)).toBe(false);
  });
  it('rejects unrecognized top-level fields', () => {
    expect(validate({ ...validEvent, accountPassword: 'never-allow-this' })).toBe(false);
  });
});
