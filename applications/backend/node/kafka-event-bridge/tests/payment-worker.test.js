import test from 'node:test';
import assert from 'node:assert/strict';
import { parsePaymentCommand, processPaymentCommand, retryTopic } from '../src/payment-worker.js';
import { InMemoryIdempotencyStore } from '../src/in-memory-idempotency-store.js';

const command = (overrides = {}) => ({ commandId:'123e4567-e89b-12d3-a456-426614174000', commandType:'PAYMENT_EXECUTE', paymentId:'pay-100', idempotencyKey:'payment-key-100', payload:{ amountMinor:2500, currency:'EUR' }, ...overrides });

test('validates payment command contract', () => assert.equal(parsePaymentCommand(JSON.stringify(command())).paymentId, 'pay-100'));
test('rejects unsupported command types', () => assert.throws(() => parsePaymentCommand(JSON.stringify(command({commandType:'UNKNOWN'})))));
test('executes once and returns stored result for duplicate delivery', async () => {
 const store = new InMemoryIdempotencyStore(); let calls=0;
 const first=await processPaymentCommand(JSON.stringify(command()), {store, execute:async () => ({status:'ACCEPTED', count:++calls})});
 const second=await processPaymentCommand(JSON.stringify(command()), {store, execute:async () => ({status:'ACCEPTED', count:++calls})});
 assert.equal(first.result.count,1); assert.equal(second.duplicate,true); assert.equal(calls,1);
});
test('rejects idempotency key reuse with different payload', async () => {
 const store=new InMemoryIdempotencyStore(); const execute=async()=>({ok:true});
 await processPaymentCommand(JSON.stringify(command()),{store,execute});
 await assert.rejects(() => processPaymentCommand(JSON.stringify(command({payload:{amountMinor:999,currency:'EUR'}})),{store,execute}), /different command/);
});
test('does not mark failed execution completed', async () => {
 const store=new InMemoryIdempotencyStore();
 await assert.rejects(() => processPaymentCommand(JSON.stringify(command()),{store,execute:async()=>{throw new Error('temporary')}}), /temporary/);
 const result=await processPaymentCommand(JSON.stringify(command()),{store,execute:async()=>({status:'RECOVERED'})});
 assert.equal(result.result.status,'RECOVERED');
});
test('builds bounded retry topic names', () => { assert.equal(retryTopic('banking.payment.commands',2),'banking.payment.commands.retry.2'); assert.throws(()=>retryTopic('x',11)); });
