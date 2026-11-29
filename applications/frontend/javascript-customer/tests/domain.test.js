import test from 'node:test';
import assert from 'node:assert/strict';
import { toMinorUnits, formatMoney } from '../src/domain/money.js';
import { validateTransferInput } from '../src/domain/transfer.js';

const valid = { sourceAccountId: '11111111-1111-4111-8111-111111111111', destinationAccountId: '22222222-2222-4222-8222-222222222222', amount: '12.34', currency: 'EUR', reference: 'Invoice 42' };

test('converts decimal amounts to integer minor units', () => {
  assert.equal(toMinorUnits('12.34'), 1234);
  assert.equal(toMinorUnits('0.1'), 10);
  assert.throws(() => toMinorUnits(0), RangeError);
  assert.throws(() => toMinorUnits('NaN'), RangeError);
});

test('formats minor units as currency', () => {
  assert.match(formatMoney(1234, 'EUR'), /12/);
  assert.throws(() => formatMoney(12.34), TypeError);
});

test('accepts a valid transfer request', () => {
  assert.deepEqual(validateTransferInput(valid), { valid: true, errors: {} });
});

test('rejects same-account transfers and invalid amounts', () => {
  const result = validateTransferInput({ ...valid, destinationAccountId: valid.sourceAccountId, amount: '-1' });
  assert.equal(result.valid, false);
  assert.ok(result.errors.destinationAccountId);
  assert.ok(result.errors.amount);
});

test('rejects malformed account identifiers and unsupported currencies', () => {
  const result = validateTransferInput({ ...valid, sourceAccountId: 'not-a-uuid', currency: 'BTC' });
  assert.ok(result.errors.sourceAccountId);
  assert.ok(result.errors.currency);
});
