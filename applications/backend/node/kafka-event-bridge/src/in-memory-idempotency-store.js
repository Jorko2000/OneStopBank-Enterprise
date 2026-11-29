/** Test/local adapter only. Replace with a durable DB implementation in production. */
export class InMemoryIdempotencyStore {
  #entries = new Map();
  async claim(key, fingerprint) {
    const existing = this.#entries.get(key);
    if (existing && existing.fingerprint !== fingerprint) return { status: 'CONFLICT' };
    if (existing?.status === 'COMPLETED') return { status: 'COMPLETED', result: existing.result };
    if (existing?.status === 'IN_PROGRESS') return { status: 'IN_PROGRESS' };
    this.#entries.set(key, { fingerprint, status: 'IN_PROGRESS' });
    return { status: 'CLAIMED' };
  }
  async complete(key, result) {
    const entry = this.#entries.get(key);
    if (!entry) throw new Error('idempotency claim not found');
    this.#entries.set(key, { ...entry, status: 'COMPLETED', result });
  }
  async fail(key, error) {
    const entry = this.#entries.get(key);
    if (entry) this.#entries.set(key, { ...entry, status: 'FAILED', error });
  }
}
