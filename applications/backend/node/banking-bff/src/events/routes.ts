import { createHash, timingSafeEqual, randomUUID } from 'node:crypto';
import type { Request, Response } from 'express';
import { z } from 'zod';
import { bankingEventHub, type BankingEvent, type BankingEventType } from './event-hub.js';
import type { RedisEventBus } from './redis-event-bus.js';
import { compareStreamIds, isValidStreamId } from './stream-cursor.js';

let distributedBus: RedisEventBus | undefined;
export function configureDistributedEventBus(bus: RedisEventBus): void { distributedBus = bus; }

const eventSchema = z.object({
  eventId: z.string().uuid().optional(),
  eventType: z.enum(['ACCOUNT_BALANCE_CHANGED', 'TRANSACTION_STATUS_CHANGED', 'RISK_REVIEW_CREATED', 'PAYMENT_POSTED']),
  subject: z.string().min(1).max(200),
  aggregateId: z.string().min(1).max(200),
  occurredAt: z.string().datetime().optional(),
  data: z.record(z.unknown()).default({})
});

function safeSecretEqual(actual: string, expected: string): boolean {
  const a = createHash('sha256').update(actual).digest();
  const b = createHash('sha256').update(expected).digest();
  return timingSafeEqual(a, b) && actual.length > 0 && expected.length > 0;
}

export async function ingestBankingEvent(req: Request, res: Response): Promise<void> {
  const expected = process.env.EVENT_INGEST_TOKEN ?? '';
  const actual = req.header('x-event-ingest-token') ?? '';
  if (!expected || !safeSecretEqual(actual, expected)) {
    res.status(401).json({ code: 'INVALID_EVENT_INGEST_CREDENTIAL' });
    return;
  }
  const parsed = eventSchema.safeParse(req.body);
  if (!parsed.success) {
    res.status(400).json({ code: 'INVALID_EVENT', details: parsed.error.flatten() });
    return;
  }
  const event: BankingEvent = {
    ...parsed.data,
    eventId: parsed.data.eventId ?? randomUUID(),
    occurredAt: parsed.data.occurredAt ?? new Date().toISOString(),
    eventType: parsed.data.eventType as BankingEventType
  };
  try {
    if (distributedBus) {
      const result = await distributedBus.publish(event);
      res.status(result.status === 'duplicate' ? 200 : 202).json({
        accepted: true, duplicate: result.status === 'duplicate', eventId: event.eventId,
        ...(result.status === 'published' ? { streamId: result.streamId } : {})
      });
      return;
    }
    bankingEventHub.publish(event);
    res.status(202).json({ accepted: true, eventId: event.eventId, delivery: 'process-local-demo' });
  } catch {
    res.status(503).json({ code: 'EVENT_BUS_UNAVAILABLE', retryable: true });
  }
}

export async function streamBankingEvents(req: Request, res: Response): Promise<void> {
  const subject = req.user!.subject;
  const requestedCursor = req.header('last-event-id') ?? '';
  if (requestedCursor && distributedBus && !isValidStreamId(requestedCursor)) {
    res.status(400).json({ code: 'INVALID_EVENT_CURSOR' });
    return;
  }
  if (requestedCursor && !distributedBus) {
    res.status(409).json({ code: 'EVENT_REPLAY_UNAVAILABLE', message: 'Reconnect replay requires Redis event storage.' });
    return;
  }

  res.status(200);
  res.set({
    'Content-Type': 'text/event-stream; charset=utf-8',
    'Cache-Control': 'no-cache, no-transform',
    Connection: 'keep-alive',
    'X-Accel-Buffering': 'no'
  });
  res.flushHeaders();
  res.write(`event: connected\ndata: ${JSON.stringify({ subject, connectedAt: new Date().toISOString(), replay: Boolean(requestedCursor) })}\n\n`);

  let replaying = Boolean(requestedCursor);
  let closed = false;
  let lastSent = requestedCursor;
  const queuedLive: BankingEvent[] = [];
  const send = (event: BankingEvent) => {
    if (closed || res.destroyed || res.writableEnded) return;
    const cursor = event.streamId;
    if (cursor && lastSent && compareStreamIds(cursor, lastSent) <= 0) return;
    if (event.subject !== subject && event.subject !== '*') {
      // Advance the reconnect cursor without disclosing another customer's event.
      if (cursor) { res.write(`id: ${cursor}\n\n`); lastSent = cursor; }
      return;
    }
    res.write(`id: ${cursor ?? event.eventId}\nevent: banking.event\ndata: ${JSON.stringify(event)}\n\n`);
    if (cursor) lastSent = cursor;
  };
  const unsubscribe = bankingEventHub.subscribe(subject, (event) => {
    if (replaying) queuedLive.push(event);
    else send(event);
  });
  const heartbeat = setInterval(() => { if (!closed && !res.destroyed) res.write(': keep-alive\n\n'); }, 20_000);
  res.on('close', () => {
    closed = true;
    clearInterval(heartbeat);
    unsubscribe();
    if (!res.writableEnded) res.end();
  });

  try {
    if (requestedCursor && distributedBus) {
      const recovered = await distributedBus.readAfter(requestedCursor, 1000);
      for (const item of recovered) send(item.event);
    }
  } catch (error) {
    const message = error instanceof Error ? error.message : 'Replay failed';
    res.write(`event: replay.error\ndata: ${JSON.stringify({ code: 'EVENT_REPLAY_FAILED', message })}\n\n`);
  } finally {
    replaying = false;
    queuedLive.sort((a, b) => {
      if (!a.streamId || !b.streamId) return 0;
      return compareStreamIds(a.streamId, b.streamId);
    });
    for (const event of queuedLive) send(event);
    queuedLive.length = 0;
  }

}
