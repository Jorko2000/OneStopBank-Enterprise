import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate, Trend } from 'k6/metrics';

const failures = new Rate('transfer_failures');
const latency = new Trend('transfer_request_duration', true);
const baseUrl = __ENV.TRANSACTION_BASE_URL || 'http://localhost:8084';
const token = __ENV.ACCESS_TOKEN || '';
const sourceAccountId = __ENV.SOURCE_ACCOUNT_ID || '';
const destinationAccountId = __ENV.DESTINATION_ACCOUNT_ID || '';

export const options = {
  scenarios: {
    smoke: { executor: 'constant-vus', vus: 1, duration: '30s' },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<1500'],
    transfer_failures: ['rate<0.01'],
  },
};

export default function () {
  if (!token || !sourceAccountId || !destinationAccountId) {
    throw new Error('Set ACCESS_TOKEN, SOURCE_ACCOUNT_ID and DESTINATION_ACCOUNT_ID');
  }

  const idempotencyKey = `k6-${__VU}-${__ITER}-${Date.now()}`;
  const response = http.post(
    `${baseUrl}/api/v1/transactions/transfers`,
    JSON.stringify({
      sourceAccountId,
      destinationAccountId,
      amountMinor: 100,
      currency: 'EUR',
      reference: 'k6 smoke test',
    }),
    {
      headers: {
        Authorization: `Bearer ${token}`,
        'Content-Type': 'application/json',
        'Idempotency-Key': idempotencyKey,
      },
    },
  );

  const ok = check(response, {
    'transfer request accepted or safely rejected': (r) =>
      [200, 201, 202, 400, 403, 409, 422].includes(r.status),
  });
  failures.add(!ok);
  latency.add(response.timings.duration);
  sleep(1);
}
