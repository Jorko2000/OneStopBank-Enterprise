import { createClient, type RedisClientType } from 'redis';
import type { BankingEvent } from './event-hub.js';

export interface StoredBankingEvent {
  streamId: string;
  event: BankingEvent;
}

const ATOMIC_APPEND_AND_PUBLISH = `
local existing = redis.call('GET', KEYS[1])
if existing then
  return { 'duplicate', '' }
end
local streamId = redis.call('XADD', KEYS[2], 'MAXLEN', '~', ARGV[3], '*',
  'eventId', ARGV[4], 'eventType', ARGV[5], 'subject', ARGV[6],
  'occurredAt', ARGV[7], 'payload', ARGV[1])
redis.call('SET', KEYS[1], streamId, 'EX', ARGV[2])
redis.call('PUBLISH', KEYS[3], cjson.encode({ streamId = streamId, payload = ARGV[1] }))
return { 'published', streamId }
`;

/** Redis Streams are the recovery journal; Pub/Sub is the low-latency fan-out signal. */
export class RedisEventBus {
  private publisher: RedisClientType;
  private subscriber: RedisClientType;
  private connected = false;
  private readonly channel: string;
  private readonly stream: string;
  private readonly dedupeTtlSeconds: number;
  private readonly maxStreamLength: number;

  constructor(url: string, options: { channel?: string; stream?: string; dedupeTtlSeconds?: number; maxStreamLength?: number } = {}) {
    this.publisher = createClient({ url });
    this.subscriber = createClient({ url });
    this.channel = options.channel ?? 'onestopbank:banking-events';
    this.stream = options.stream ?? 'onestopbank:banking-events:stream';
    this.dedupeTtlSeconds = options.dedupeTtlSeconds ?? 7 * 24 * 60 * 60;
    this.maxStreamLength = options.maxStreamLength ?? 100_000;
  }

  async connect(onEvent: (event: BankingEvent, streamId: string) => void): Promise<void> {
    this.publisher.on('error', (error) => console.error('Redis publisher error', error));
    this.subscriber.on('error', (error) => console.error('Redis subscriber error', error));
    await Promise.all([this.publisher.connect(), this.subscriber.connect()]);
    await this.subscriber.subscribe(this.channel, (message) => {
      try {
        const envelope = JSON.parse(message) as { streamId?: string; payload?: string };
        if (!envelope.streamId || !envelope.payload) throw new Error('Invalid event envelope');
        const event = JSON.parse(envelope.payload) as BankingEvent;
        onEvent({ ...event, streamId: envelope.streamId }, envelope.streamId);
      } catch (error) { console.error('Discarded malformed Redis event payload', error); }
    });
    this.connected = true;
  }

  /** Deduplication marker, stream append and Pub/Sub notification execute atomically. */
  async publish(event: BankingEvent): Promise<{ status: 'published'; streamId: string } | { status: 'duplicate' }> {
    if (!this.connected) throw new Error('Redis event bus is not connected');
    const dedupeKey = `onestopbank:event:seen:${event.eventId}`;
    const serialized = JSON.stringify(event);
    const result = await this.publisher.eval(ATOMIC_APPEND_AND_PUBLISH, {
      keys: [dedupeKey, this.stream, this.channel],
      arguments: [serialized, String(this.dedupeTtlSeconds), String(this.maxStreamLength), event.eventId,
        event.eventType, event.subject, event.occurredAt]
    }) as string[];
    if (result[0] === 'duplicate') return { status: 'duplicate' };
    if (result[0] !== 'published' || !result[1]) throw new Error('Redis atomic event append failed');
    return { status: 'published', streamId: result[1] };
  }

  /** Read events strictly after a Redis Stream ID for SSE reconnection. */
  async readAfter(streamId: string, limit = 1000): Promise<StoredBankingEvent[]> {
    if (!this.connected) throw new Error('Redis event bus is not connected');
    if (!/^\d+-\d+$/.test(streamId)) throw new Error('Invalid Redis Stream cursor');
    const rows = await this.publisher.xRange(this.stream, `(${streamId}`, '+', { COUNT: limit + 1 });
    if (rows.length > limit) throw new Error(`Event replay exceeds the ${limit} event safety limit`);
    return rows.map((row) => {
      const payload = row.message.payload;
      if (!payload) throw new Error(`Stream entry ${row.id} has no event payload`);
      return { streamId: row.id, event: { ...(JSON.parse(payload) as BankingEvent), streamId: row.id } };
    });
  }

  async healthCheck(): Promise<boolean> {
    if (!this.connected) return false;
    return (await this.publisher.ping()) === 'PONG';
  }

  async close(): Promise<void> {
    this.connected = false;
    await Promise.allSettled([
      this.publisher.isOpen ? this.publisher.quit() : Promise.resolve(),
      this.subscriber.isOpen ? this.subscriber.quit() : Promise.resolve()
    ]);
  }
}
