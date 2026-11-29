import test from 'node:test';
import assert from 'node:assert/strict';
import { buildDeadLetter, validateDeadLetter, createReplayRequest, correlationHeaders } from '../../src/dlq/dead-letter.js';

const command = { commandId:'123e4567-e89b-42d3-a456-426614174000', commandType:'PAYMENT_EXECUTE', paymentId:'pay-100', idempotencyKey:'payment-key-100', payload:{amountMinor:1250,currency:'EUR'} };
const raw = Buffer.from(JSON.stringify(command));
const record = () => buildDeadLetter({topic:'banking.payment.commands',partition:2,offset:'19',key:'pay-100',value:raw,error:new Error('adapter unavailable'),now:new Date('2026-01-01T00:00:00Z')});

test('dead-letter captures source coordinates and payload checksum',()=>{
 const dlq=record(); const checked=validateDeadLetter(dlq);
 assert.equal(dlq.original.partition,2); assert.equal(checked.decodedPayload.toString(),raw.toString());
});
test('tampered dead-letter payload is rejected',()=>{
 const dlq=record(); dlq.payload=Buffer.from('tampered').toString('base64');
 assert.throws(()=>validateDeadLetter(dlq),/checksum/);
});
test('replay requires admin role and an operational reason',()=>{
 const dlq=record();
 assert.throws(()=>createReplayRequest(dlq,{operatorId:'ops',reason:'manual retry requested',roles:[]}),/administrator role/);
 assert.throws(()=>createReplayRequest(dlq,{operatorId:'ops',reason:'retry',roles:['PAYMENT_OPERATIONS_ADMIN']}),/at least 10/);
});
test('authorized replay creates a new command identity and preserves original',()=>{
 const dlq=record(); const replay=createReplayRequest(dlq,{operatorId:'operator-7',reason:'Adapter incident resolved; replay approved',roles:['PAYMENT_OPERATIONS_ADMIN'],now:new Date('2026-01-02T00:00:00Z')});
 assert.notEqual(replay.replayCommand.commandId,command.commandId); assert.equal(replay.replayCommand.replayOf,command.commandId);
 assert.equal(dlq.replayCount,0); assert.equal(replay.requestedBy,'operator-7');
});
test('non-payment payload cannot be replayed',()=>{
 const dlq=buildDeadLetter({topic:'other',partition:0,offset:1,value:Buffer.from('{"commandType":"DELETE_ALL"}'),error:'bad'});
 assert.throws(()=>createReplayRequest(dlq,{operatorId:'ops',reason:'Approved operational replay',roles:['PAYMENT_OPERATIONS_ADMIN']}),/not a replayable/);
});
test('correlation headers propagate only valid traceparent',()=>{
 const h=correlationHeaders({correlationId:'c-1',causationId:'e-1',traceparent:'00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01'});
 assert.equal(h['x-correlation-id'],'c-1'); assert.ok(h.traceparent);
 assert.equal(correlationHeaders({traceparent:'invalid'}).traceparent,undefined);
});
