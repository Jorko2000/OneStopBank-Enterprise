import test from 'node:test';
import assert from 'node:assert/strict';
import { applyPaymentEvent } from '../src/projection/payment-projection.js';

function fakePool({ duplicate=false }={}) { const calls=[]; return {calls,async connect(){return {async query(sql,args){calls.push({sql,args});if(sql.includes('RETURNING event_id'))return {rowCount:duplicate?0:1};if(sql.includes('RETURNING payment_id'))return {rowCount:1};return {rowCount:1};},release(){}};}}; }
const event={eventId:'11111111-1111-4111-8111-111111111111',eventType:'PAYMENT_POSTED',subject:'PAY-100',aggregateId:'22222222-2222-4222-8222-222222222222',occurredAt:'2026-11-29T00:00:00Z',sourceTopic:'banking.payment.events',data:{paymentId:'22222222-2222-4222-8222-222222222222',paymentReference:'PAY-100',amountMinor:12500,currency:'EUR'}};
test('projects payment event and writes inbox, projection and audit atomically',async()=>{const p=fakePool();const r=await applyPaymentEvent(p,event);assert.equal(r.duplicate,false);assert.ok(p.calls.some(x=>x.sql.includes('payment_event_inbox')));assert.ok(p.calls.some(x=>x.sql.includes('payment_operations_record')));assert.ok(p.calls.some(x=>x.sql.includes('payment_operations_audit')));assert.equal(p.calls.at(-1).sql,'COMMIT');});
test('duplicate event is acknowledged without reapplying projection',async()=>{const p=fakePool({duplicate:true});const r=await applyPaymentEvent(p,event);assert.equal(r.duplicate,true);assert.equal(p.calls.some(x=>x.sql.includes('payment_operations_record')),false);});
test('invalid event rolls back',async()=>{const p=fakePool();await assert.rejects(()=>applyPaymentEvent(p,{...event,data:{...event.data,amountMinor:-1}}));assert.equal(p.calls.at(-1).sql,'ROLLBACK');});
