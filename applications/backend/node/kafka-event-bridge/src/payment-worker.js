/** Payment command processing primitives. Storage and business execution are injected. */
export const PAYMENT_COMMANDS = new Set(['PAYMENT_EXECUTE', 'PAYMENT_CANCEL', 'PAYMENT_RECONCILE']);

export function parsePaymentCommand(raw) {
  const command = JSON.parse(Buffer.isBuffer(raw) ? raw.toString('utf8') : String(raw));
  if (!command || typeof command !== 'object' || Array.isArray(command)) throw new Error('Command must be an object');
  if (typeof command.commandId !== 'string' || !/^[0-9a-f-]{36}$/i.test(command.commandId)) throw new Error('commandId must be a UUID');
  if (!PAYMENT_COMMANDS.has(command.commandType)) throw new Error('Unsupported payment command');
  if (typeof command.paymentId !== 'string' || !command.paymentId.trim()) throw new Error('paymentId is required');
  if (typeof command.idempotencyKey !== 'string' || command.idempotencyKey.length < 8 || command.idempotencyKey.length > 160) throw new Error('idempotencyKey must contain 8-160 characters');
  if (!command.payload || typeof command.payload !== 'object' || Array.isArray(command.payload)) throw new Error('payload must be an object');
  return command;
}

/** The store contract: claim(key,fingerprint), complete(key,result), fail(key,error). */
export async function processPaymentCommand(raw, { store, execute }) {
  const command = parsePaymentCommand(raw);
  const fingerprint = JSON.stringify({ commandType: command.commandType, paymentId: command.paymentId, payload: command.payload });
  const claim = await store.claim(command.idempotencyKey, fingerprint);
  if (claim.status === 'CONFLICT') throw new Error('Idempotency key reused with a different command');
  if (claim.status === 'COMPLETED') return { duplicate: true, result: claim.result };
  if (claim.status === 'IN_PROGRESS') return { duplicate: true, pending: true };
  try {
    const result = await execute(command);
    await store.complete(command.idempotencyKey, result);
    return { duplicate: false, result };
  } catch (error) {
    await store.fail(command.idempotencyKey, String(error?.message ?? error));
    throw error;
  }
}

export function retryTopic(topic, attempt) {
  if (!Number.isInteger(attempt) || attempt < 1 || attempt > 10) throw new Error('retry attempt must be 1-10');
  return `${topic}.retry.${attempt}`;
}
