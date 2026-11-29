import { EventEmitter } from 'node:events';

export type BankingEventType = 'ACCOUNT_BALANCE_CHANGED' | 'TRANSACTION_STATUS_CHANGED' | 'RISK_REVIEW_CREATED' | 'PAYMENT_POSTED';
export interface BankingEvent {
  eventId: string;
  eventType: BankingEventType;
  subject: string;
  aggregateId: string;
  occurredAt: string;
  data: Record<string, unknown>;
  /** Redis Stream entry ID used as the SSE resume cursor; absent in local demo mode. */
  streamId?: string;
}

/** Process-local fan-out for the demo BFF. Durable delivery belongs in Kafka. */
export class BankingEventHub {
  private readonly emitter = new EventEmitter();
  constructor(private readonly maxListeners = 500) { this.emitter.setMaxListeners(maxListeners); }

  publish(event: BankingEvent): void { this.emitter.emit('event', event); }

  subscribe(subject: string, listener: (event: BankingEvent) => void): () => void {
    const handler = (event: BankingEvent) => {
      if (event.subject === subject || event.subject === '*') listener(event);
    };
    this.emitter.on('event', handler);
    return () => this.emitter.off('event', handler);
  }

  get listenerCount(): number { return this.emitter.listenerCount('event'); }
}

export const bankingEventHub = new BankingEventHub();
