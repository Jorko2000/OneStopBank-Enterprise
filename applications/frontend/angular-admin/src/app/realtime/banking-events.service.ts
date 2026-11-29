import { Injectable, NgZone } from '@angular/core';
import { Observable } from 'rxjs';
import { KeycloakService } from '../auth/keycloak.service';

export interface BankingEvent {
  eventId: string;
  eventType: 'ACCOUNT_BALANCE_CHANGED' | 'TRANSACTION_STATUS_CHANGED' | 'RISK_REVIEW_CREATED' | 'PAYMENT_POSTED';
  subject: string;
  aggregateId: string;
  occurredAt: string;
  data: Record<string, unknown>;
}

@Injectable({ providedIn: 'root' })
export class BankingEventsService {
  constructor(private readonly auth: KeycloakService, private readonly zone: NgZone) {}

  events(): Observable<BankingEvent> {
    return new Observable((subscriber) => {
      const controller = new AbortController();
      const wait = (ms: number) => new Promise<void>((resolve) => {
        if (controller.signal.aborted) return resolve();
        const timer = setTimeout(done, ms);
        function done() { clearTimeout(timer); controller.signal.removeEventListener('abort', done); resolve(); }
        controller.signal.addEventListener('abort', done, { once: true });
      });
      void (async () => {
        let lastEventId = '';
        let retryDelay = 1000;
        while (!controller.signal.aborted) {
          try {
            const token = await this.auth.getAccessToken();
            if (!token) throw new Error('Authenticated session required.');
            const headers: Record<string, string> = { Authorization: `Bearer ${token}`, Accept: 'text/event-stream' };
            if (lastEventId) headers['Last-Event-ID'] = lastEventId;
            const response = await fetch('/api/v1/events/stream', { headers, signal: controller.signal });
            if (!response.ok || !response.body) throw new Error(`Live event stream returned ${response.status}.`);
            retryDelay = 1000;
            const reader = response.body.getReader();
            const decoder = new TextDecoder();
            let buffer = '';
            while (!controller.signal.aborted) {
              const { value, done } = await reader.read();
              if (done) break;
              buffer += decoder.decode(value, { stream: true });
              let boundary: number;
              while ((boundary = buffer.indexOf('\n\n')) >= 0) {
                const frame = buffer.slice(0, boundary).replace(/\r/g, ''); buffer = buffer.slice(boundary + 2);
                const id = frame.split('\n').find((line) => line.startsWith('id:'));
                if (id) lastEventId = id.slice(3).trim();
                const data = frame.split('\n').filter((line) => line.startsWith('data:')).map((line) => line.slice(5).trim()).join('\n');
                if (!data) continue;
                try {
                  const event = JSON.parse(data) as Partial<BankingEvent>;
                  if (event.eventId && event.eventType && event.subject && event.aggregateId) this.zone.run(() => subscriber.next(event as BankingEvent));
                } catch { /* Ignore invalid event frames. */ }
              }
            }
          } catch {
            // Retry with a fresh access token; transient network/auth refresh failures do not end the observable.
          }
          await wait(retryDelay);
          retryDelay = Math.min(retryDelay * 2, 30_000);
        }
        if (!controller.signal.aborted) this.zone.run(() => subscriber.complete());
      })();
      return () => controller.abort();
    });
  }
}
