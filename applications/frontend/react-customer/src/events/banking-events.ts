export interface BankingEvent {
  eventId: string;
  eventType: 'ACCOUNT_BALANCE_CHANGED' | 'TRANSACTION_STATUS_CHANGED' | 'RISK_REVIEW_CREATED' | 'PAYMENT_POSTED';
  subject: string;
  aggregateId: string;
  occurredAt: string;
  data: Record<string, unknown>;
}

const wait = (ms: number, signal: AbortSignal) => new Promise<void>((resolve) => {
  if (signal.aborted) return resolve();
  const timer = setTimeout(done, ms);
  function done() { clearTimeout(timer); signal.removeEventListener('abort', done); resolve(); }
  signal.addEventListener('abort', done, { once: true });
});

export async function connectBankingEvents(
  tokenProvider: () => Promise<string | undefined>,
  onEvent: (event: BankingEvent) => void,
  onStatus?: (status: 'connected' | 'disconnected') => void
): Promise<() => void> {
  const controller = new AbortController();
  void (async () => {
    let lastEventId = '';
    let retryDelay = 1000;
    while (!controller.signal.aborted) {
      try {
        const token = await tokenProvider();
        if (!token) throw new Error('An authenticated session is required for live updates.');
        const headers: Record<string, string> = { Authorization: `Bearer ${token}`, Accept: 'text/event-stream' };
        if (lastEventId) headers['Last-Event-ID'] = lastEventId;
        const response = await fetch('/api/v1/events/stream', { headers, signal: controller.signal });
        if (!response.ok || !response.body) throw new Error(`Live updates unavailable (${response.status}).`);
        retryDelay = 1000;
        onStatus?.('connected');
        const reader = response.body.getReader();
        const decoder = new TextDecoder();
        let buffer = '';
        while (!controller.signal.aborted) {
          const { value, done } = await reader.read();
          if (done) break;
          buffer += decoder.decode(value, { stream: true });
          let boundary: number;
          while ((boundary = buffer.indexOf('\n\n')) >= 0) {
            const frame = buffer.slice(0, boundary).replace(/\r/g, '');
            buffer = buffer.slice(boundary + 2);
            const id = frame.split('\n').find((line) => line.startsWith('id:'));
            if (id) lastEventId = id.slice(3).trim();
            const data = frame.split('\n').filter((line) => line.startsWith('data:')).map((line) => line.slice(5).trim()).join('\n');
            if (!data) continue;
            try {
              const parsed = JSON.parse(data) as Partial<BankingEvent>;
              if (parsed.eventId && parsed.eventType && parsed.subject && parsed.aggregateId) onEvent(parsed as BankingEvent);
            } catch { /* Ignore malformed frames; the stream remains usable. */ }
          }
        }
        if (!controller.signal.aborted) onStatus?.('disconnected');
      } catch {
        if (controller.signal.aborted) break;
        onStatus?.('disconnected');
      }
      await wait(retryDelay, controller.signal);
      retryDelay = Math.min(retryDelay * 2, 30_000);
    }
  })();
  return () => controller.abort();
}
