import test from 'node:test';
import assert from 'node:assert/strict';
import { PaymentOperationsService } from '../../src/operations/payment-operations.js';

function fixture() { let t = new Date('2026-01-01T00:00:00.000Z'); return new PaymentOperationsService({ clock: () => new Date(t) }); }
test('register, transition and audit trail are recorded', () => {
 const s=fixture(); s.register({paymentId:'p-1',status:'CREATED',amountMinor:1200,currency:'EUR'});
 const row=s.transition('p-1','RESERVED',{actor:'ops-user',expectedVersion:0});
 assert.equal(row.version,1); assert.equal(s.audit({paymentId:'p-1'}).length,2);
});
test('optimistic version conflict prevents stale operator update', () => {
 const s=fixture(); s.register({paymentId:'p-2'}); s.transition('p-2','RESERVED',{actor:'a',expectedVersion:0});
 assert.throws(()=>s.transition('p-2','DISPATCHED',{actor:'b',expectedVersion:0}),/version conflict/);
});
test('manual replay requires authorization and eligible state', () => {
 const s=fixture(); s.register({paymentId:'p-3'}); s.transition('p-3','RESERVED',{actor:'worker'});
 s.transition('p-3','DISPATCHED',{actor:'worker'}); s.transition('p-3','FAILED',{actor:'worker',reason:'gateway timeout'});
 assert.throws(()=>s.replay('p-3',{actor:'ops',reason:'investigated'}),/authorization/);
 assert.equal(s.replay('p-3',{actor:'ops',reason:'investigated',authorized:true}).status,'RETRY_QUEUED');
});
test('listing filters and paginates',()=>{
 const s=fixture(); s.register({paymentId:'a',currency:'EUR'}); s.register({paymentId:'b',currency:'USD'});
 assert.equal(s.list({currency:'EUR',limit:1}).total,1);
});
test('SLA metrics count old non-terminal payments',()=>{
 const s=fixture(); s.register({paymentId:'old',createdAt:'2025-12-31T23:00:00.000Z'});
 assert.equal(s.metrics({now:new Date('2026-01-01T00:00:00Z'),slaMinutes:15}).overdueNonTerminal,1);
});
test('invalid transitions and missing reason are rejected',()=>{
 const s=fixture(); s.register({paymentId:'p'});
 assert.throws(()=>s.transition('p','SETTLED',{actor:'ops'}),/invalid payment transition/);
 assert.throws(()=>s.transition('p','CANCELLED',{actor:'ops'}),/reason is required/);
});
