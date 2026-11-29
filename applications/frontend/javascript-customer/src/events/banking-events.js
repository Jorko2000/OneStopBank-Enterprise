function wait(ms, signal) {
  return new Promise((resolve) => {
    if (signal.aborted) return resolve();
    const timer = setTimeout(done, ms);
    function done() { clearTimeout(timer); signal.removeEventListener('abort', done); resolve(); }
    signal.addEventListener('abort', done, { once: true });
  });
}

export function connectBankingEvents({ baseUrl = '', tokenProvider, onEvent, onStatus = () => undefined }) {
  const controller = new AbortController();
  const completion = (async () => {
    let lastEventId = '';
    let retryDelay = 1000;
    while (!controller.signal.aborted) {
      try {
        const token = await tokenProvider();
        if (!token) throw new Error('Sign in to receive live updates.');
        const headers = { Authorization: `Bearer ${token}`, Accept: 'text/event-stream' };
        if (lastEventId) headers['Last-Event-ID'] = lastEventId;
        const response = await fetch(`${baseUrl}/api/v1/events/stream`, { headers, signal: controller.signal });
        if (!response.ok || !response.body) throw new Error(`Live updates unavailable (${response.status}).`);
        retryDelay = 1000;
        onStatus('connected');
        const reader = response.body.getReader();
        const decoder = new TextDecoder();
        let buffer = '';
        while (!controller.signal.aborted) {
          const { value, done } = await reader.read();
          if (done) break;
          buffer += decoder.decode(value, { stream: true });
          let boundary;
          while ((boundary = buffer.indexOf('\n\n')) >= 0) {
            const frame = buffer.slice(0, boundary).replace(/\r/g, '');
            buffer = buffer.slice(boundary + 2);
            const id = frame.split('\n').find(line => line.startsWith('id:'));
            if (id) lastEventId = id.slice(3).trim();
            const eventName = frame.split('\n').find(line => line.startsWith('event:'))?.slice(6).trim();
            if (eventName === 'replay.error') onStatus('disconnected', new Error('Some live events could not be replayed; refreshing account data is recommended.'));
            const data = frame.split('\n').filter(line => line.startsWith('data:')).map(line => line.slice(5).trim()).join('\n');
            if (!data) continue;
            try { const event = JSON.parse(data); if (event.eventId && event.eventType) onEvent(event); } catch { /* Ignore malformed event frames. */ }
          }
        }
        if (!controller.signal.aborted) onStatus('disconnected', new Error('Live event stream ended; reconnecting.'));
      } catch (error) {
        if (controller.signal.aborted) break;
        onStatus('disconnected', error);
      }
      await wait(retryDelay, controller.signal);
      retryDelay = Math.min(retryDelay * 2, 30_000);
    }
  })();
  return { close: () => controller.abort(), completion };
}
