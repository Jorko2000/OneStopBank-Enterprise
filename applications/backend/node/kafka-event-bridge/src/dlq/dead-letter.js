import { createHash, randomUUID } from 'node:crypto';

const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;
const REPLAYABLE = new Set(['PAYMENT_EXECUTE', 'PAYMENT_CANCEL', 'PAYMENT_RECONCILE']);

export function buildDeadLetter({ topic, partition, offset, key, value, error, headers = {}, now = new Date() }) {
  if (!topic || !Number.isInteger(partition) || !Number.isInteger(Number(offset))) throw new Error('Kafka source coordinates are required');
  const raw = Buffer.isBuffer(value) ? value : Buffer.from(String(value ?? ''), 'utf8');
  const messageId = randomUUID();
  return {
    deadLetterId: messageId,
    original: { topic, partition, offset: String(offset), key: key == null ? null : String(key) },
    payload: raw.toString('base64'),
    payloadSha256: createHash('sha256').update(raw).digest('hex'),
    headers: Object.fromEntries(Object.entries(headers).map(([k,v]) => [k, Buffer.isBuffer(v) ? v.toString('base64') : String(v)])),
    error: { name: String(error?.name ?? 'Error').slice(0,120), message: String(error?.message ?? error ?? 'Unknown failure').slice(0,1000) },
    failedAt: now.toISOString(),
    replayCount: 0
  };
}

export function validateDeadLetter(record) {
  if (!record || !UUID.test(record.deadLetterId ?? '') || !record.original?.topic || !Number.isInteger(record.original.partition)) throw new Error('Invalid dead-letter record');
  if (typeof record.payload !== 'string' || typeof record.payloadSha256 !== 'string') throw new Error('Dead-letter payload is invalid');
  const bytes = Buffer.from(record.payload, 'base64');
  const digest = createHash('sha256').update(bytes).digest('hex');
  if (digest !== record.payloadSha256) throw new Error('Dead-letter payload checksum mismatch');
  return { ...record, decodedPayload: bytes };
}

/** Builds a new replay envelope; never mutates or deletes the original dead-letter record. */
export function createReplayRequest(record, { operatorId, reason, roles = [], now = new Date() }) {
  const valid = validateDeadLetter(record);
  if (!operatorId || !String(operatorId).trim() || !reason || String(reason).trim().length < 10) throw new Error('Operator identity and a reason of at least 10 characters are required');
  if (!roles.includes('PAYMENT_OPERATIONS_ADMIN')) throw new Error('Payment operations administrator role is required');
  let command;
  try { command = JSON.parse(valid.decodedPayload.toString('utf8')); } catch { throw new Error('Dead-letter payload is not valid JSON'); }
  if (!REPLAYABLE.has(command.commandType)) throw new Error('Dead-letter payload is not a replayable payment command');
  if (typeof command.commandId !== 'string' || !UUID.test(command.commandId) || typeof command.paymentId !== 'string' || !command.paymentId.trim()) throw new Error('Payment command identity is invalid');
  return {
    replayRequestId: randomUUID(),
    deadLetterId: record.deadLetterId,
    originalCommandId: command.commandId,
    replayCommand: { ...command, commandId: randomUUID(), replayOf: command.commandId, replayRequestedBy: String(operatorId), replayRequestedAt: now.toISOString() },
    requestedBy: String(operatorId), reason: String(reason).trim(), requestedAt: now.toISOString()
  };
}

export function correlationHeaders({ correlationId, traceparent, causationId } = {}) {
  const result = {};
  if (correlationId) result['x-correlation-id'] = String(correlationId);
  if (causationId) result['x-causation-id'] = String(causationId);
  if (traceparent && /^00-[0-9a-f]{32}-[0-9a-f]{16}-[0-9a-f]{2}$/i.test(traceparent)) result.traceparent = traceparent;
  return result;
}
