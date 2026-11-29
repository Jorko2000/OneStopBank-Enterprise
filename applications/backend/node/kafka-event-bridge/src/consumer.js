import { Kafka, logLevel } from 'kafkajs';
import { parseBankingEvent, retryDelay } from './event.js';

const brokers = (process.env.KAFKA_BROKERS ?? 'localhost:9092').split(',').map(x => x.trim()).filter(Boolean);
const topics = (process.env.KAFKA_TOPICS ?? 'banking.account.events,banking.transaction.events,banking.payment.events,banking.risk.events').split(',').map(x => x.trim()).filter(Boolean);
const bffUrl = process.env.BFF_INTERNAL_EVENTS_URL ?? 'http://host.docker.internal:8091/internal/v1/events';
const ingestToken = process.env.EVENT_INGEST_TOKEN ?? '';
const maxAttempts = Number(process.env.FORWARD_MAX_ATTEMPTS ?? 5);
const kafka = new Kafka({ clientId: 'onestopbank-event-bridge', brokers, logLevel: logLevel.INFO });
const consumer = kafka.consumer({ groupId: process.env.KAFKA_GROUP_ID ?? 'onestopbank-bff-event-bridge', allowAutoTopicCreation: false });
const producer = kafka.producer();
let stopping = false;

async function sendToDlq(message, topic, error) {
  await producer.send({ topic: `${topic}.DLQ`, messages: [{ key: message.key, value: message.value, headers: { ...message.headers, 'bridge-error': Buffer.from(String(error.message).slice(0, 500)), 'original-topic': Buffer.from(topic) } }] });
}

async function forward(event) {
  if (!ingestToken) throw new Error('EVENT_INGEST_TOKEN is not configured');
  const response = await fetch(bffUrl, {
    method: 'POST',
    headers: { 'content-type': 'application/json', 'x-event-ingest-token': ingestToken },
    body: JSON.stringify(event),
    signal: AbortSignal.timeout(5000)
  });
  if (!response.ok) throw new Error(`BFF returned HTTP ${response.status}`);
}

async function processMessage({ topic, partition, message, heartbeat, pause }) {
  let event;
  try {
    event = parseBankingEvent(message.value, topic);
  } catch (error) {
    await sendToDlq(message, topic, error);
    console.error(JSON.stringify({ level: 'error', message: 'Invalid event sent to DLQ', topic, partition, offset: message.offset, error: error.message }));
    return;
  }

  let lastError;
  for (let attempt = 1; attempt <= maxAttempts && !stopping; attempt += 1) {
    try {
      await forward(event);
      console.info(JSON.stringify({ level: 'info', message: 'Event forwarded', eventId: event.eventId, topic, partition, offset: message.offset }));
      return;
    } catch (error) {
      lastError = error;
      if (attempt < maxAttempts) await new Promise(resolve => setTimeout(resolve, retryDelay(attempt)));
    }
  }
  await sendToDlq(message, topic, lastError ?? new Error('Bridge is shutting down'));
  console.error(JSON.stringify({ level: 'error', message: 'Forwarding exhausted; event sent to DLQ', eventId: event.eventId, topic, partition, offset: message.offset, error: lastError?.message }));
}

async function shutdown(signal) {
  if (stopping) return;
  stopping = true;
  console.info(`Received ${signal}; stopping Kafka bridge`);
  try { await consumer.stop(); } catch {}
  try { await consumer.disconnect(); } catch {}
  try { await producer.disconnect(); } catch {}
  process.exit(0);
}

process.on('SIGINT', () => void shutdown('SIGINT'));
process.on('SIGTERM', () => void shutdown('SIGTERM'));

await producer.connect();
await consumer.connect();
for (const topic of topics) await consumer.subscribe({ topic, fromBeginning: false });
console.info(JSON.stringify({ level: 'info', message: 'Kafka event bridge started', brokers, topics, groupId: process.env.KAFKA_GROUP_ID ?? 'onestopbank-bff-event-bridge', bffUrl }));
await consumer.run({
  autoCommit: false,
  eachBatchAutoResolve: false,
  eachBatch: async ({ batch, resolveOffset, heartbeat, isRunning, isStale }) => {
    for (const message of batch.messages) {
      if (!isRunning() || isStale()) break;
      await processMessage({ topic: batch.topic, partition: batch.partition, message, heartbeat });
      // processMessage forwards or DLQs before this offset is acknowledged.
      resolveOffset(message.offset);
      await heartbeat();
    }
    const last = batch.messages.at(-1);
    if (last && isRunning() && !isStale()) {
      await consumer.commitOffsets([{ topic: batch.topic, partition: batch.partition, offset: (BigInt(last.offset) + 1n).toString() }]);
    }
  }
});
