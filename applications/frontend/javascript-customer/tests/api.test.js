import test from 'node:test';
import assert from 'node:assert/strict';
import { BankingClient, BankingApiError } from '../src/api/banking-client.js';

const ok = (payload, status = 200) => ({ ok: status >= 200 && status < 300, status, json: async () => payload });

test('health endpoint returns the BFF payload', async () => {
  const client = new BankingClient({ fetchImpl: async (url) => { assert.equal(url, 'http://localhost:8091/health/live'); return ok({ status: 'UP' }); } });
  assert.deepEqual(await client.health(), { status: 'UP' });
});

test('transfer validation sends integer minor units to the BFF', async () => {
  const client = new BankingClient({ fetchImpl: async (_url, options) => {
    const body = JSON.parse(options.body);
    assert.equal(body.amountMinor, 2550);
    assert.equal(body.currency, 'EUR');
    assert.equal(options.method, 'POST');
    return ok({ accepted: true });
  } });
  const result = await client.validateTransfer({ sourceAccountId: 'a', destinationAccountId: 'b', amount: '25.50', currency: 'EUR' });
  assert.equal(result.accepted, true);
});

test('non-success responses become typed API errors', async () => {
  const client = new BankingClient({ fetchImpl: async () => ok({ code: 'SAME_ACCOUNT_TRANSFER' }, 422) });
  await assert.rejects(client.health(), (error) => error instanceof BankingApiError && error.status === 422 && error.code === 'SAME_ACCOUNT_TRANSFER');
});

test('network failures are reported as a safe API error', async () => {
  const client = new BankingClient({ fetchImpl: async () => { throw new Error('private network detail'); } });
  await assert.rejects(client.health(), (error) => error instanceof BankingApiError && error.code === 'NETWORK_ERROR' && !error.message.includes('private network detail'));
});
