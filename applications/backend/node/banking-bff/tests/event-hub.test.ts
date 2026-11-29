import { afterEach, describe, expect, it } from 'vitest';
import { BankingEventHub, type BankingEvent } from '../src/events/event-hub.js';

const event = (subject: string): BankingEvent => ({
  eventId: crypto.randomUUID(), eventType: 'TRANSACTION_STATUS_CHANGED', subject,
  aggregateId: 'txn-123', occurredAt: new Date().toISOString(), data: { status: 'POSTED' }
});

describe('BankingEventHub', () => {
  let hub: BankingEventHub;
  afterEach(() => { hub = undefined as unknown as BankingEventHub; });
  it('delivers an event only to the matching subject', () => {
    hub = new BankingEventHub();
    const received: BankingEvent[] = [];
    hub.subscribe('customer-1', (item) => received.push(item));
    hub.publish(event('customer-2'));
    hub.publish(event('customer-1'));
    expect(received).toHaveLength(1);
    expect(received[0].subject).toBe('customer-1');
  });
  it('supports explicit broadcast events', () => {
    hub = new BankingEventHub();
    const received: BankingEvent[] = [];
    hub.subscribe('customer-1', (item) => received.push(item));
    hub.publish(event('*'));
    expect(received).toHaveLength(1);
  });
  it('removes subscribers when they disconnect', () => {
    hub = new BankingEventHub();
    const unsubscribe = hub.subscribe('customer-1', () => undefined);
    expect(hub.listenerCount).toBe(1);
    unsubscribe();
    expect(hub.listenerCount).toBe(0);
  });
});
