import { toMinorUnits } from '../domain/money.js';

export class BankingApiError extends Error {
  constructor(message, status = 0, code = 'NETWORK_ERROR') { super(message); this.name = 'BankingApiError'; this.status = status; this.code = code; }
}

export class BankingClient {
  constructor({ baseUrl = 'http://localhost:8091', fetchImpl = globalThis.fetch, timeoutMs = 5000, tokenProvider } = {}) {
    if (typeof fetchImpl !== 'function') throw new TypeError('A Fetch API implementation is required.');
    this.baseUrl = baseUrl.replace(/\/$/, ''); this.fetchImpl = fetchImpl; this.timeoutMs = timeoutMs; this.tokenProvider = tokenProvider;
  }

  async request(path, options = {}) {
    let response;
    try {
      const token = await this.tokenProvider?.();
      if (this.tokenProvider && !token && path.startsWith('/api/')) throw new BankingApiError('Sign in to continue.', 401, 'UNAUTHENTICATED');
      response = await this.fetchImpl(`${this.baseUrl}${path}`, {
        ...options,
        headers: { Accept: 'application/json', ...(options.body ? { 'Content-Type': 'application/json' } : {}), ...(token ? { Authorization: `Bearer ${token}` } : {}), ...options.headers },
        signal: AbortSignal.timeout(this.timeoutMs)
      });
    } catch (error) {
      if (error instanceof BankingApiError) throw error;
      throw new BankingApiError(error?.name === 'TimeoutError' ? 'Banking API request timed out.' : 'Banking API is unavailable. Check that the BFF is running.', 0, 'NETWORK_ERROR');
    }
    const payload = await response.json().catch(() => ({}));
    if (!response.ok) throw new BankingApiError(payload.message ?? payload.code ?? 'Banking API request failed.', response.status, payload.code ?? 'REQUEST_FAILED');
    return payload;
  }

  health() { return this.request('/health/live'); }
  session() { return this.request('/api/v1/session'); }

  validateTransfer({ sourceAccountId, destinationAccountId, amount, currency, reference }) {
    return this.request('/api/v1/transfers/validate', {
      method: 'POST',
      body: JSON.stringify({ sourceAccountId, destinationAccountId, amountMinor: toMinorUnits(amount), currency, reference: reference || undefined })
    });
  }
}
