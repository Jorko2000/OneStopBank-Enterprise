import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate, Trend } from 'k6/metrics';

const failures = new Rate('transfer_failures');
const latency = new Trend('transfer_latency', true);
const baseUrl = __ENV.TRANSACTION_BASE_URL || 'http://localhost:8084';
const token = __ENV.ACCESS_TOKEN || '';
const sourceAccountId = __ENV.SOURCE_ACCOUNT_ID || '';
const destinationAccountId = __ENV.DESTINATION_ACCOUNT_ID || '';

export const options = {
  scenarios: {
    transfer_load: {
      executor: 'ramping-arrival-rate',
      startRate: 1,
      timeUnit: '1s',
      preAllocatedVUs: 5,
      maxVUs: 30,
      stages: [
        { duration: '2m', target: 3 },
        { duration: '3m', target: 8 },
        { duration: '2m', target: 0 },
      ],
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.03'],
    http_req_duration: ['p(95)<1200', 'p(99)<2500'],
    transfer_failures: ['rate<0.03'],
    transfer_latency: ['p(95)<1200'],
  },
};

export function setup() {
  if (!token || !sourceAccountId || !destinationAccountId) {
    throw new Error('Set ACCESS_TOKEN, SOURCE_ACCOUNT_ID and DESTINATION_ACCOUNT_ID.');
  }
  if (sourceAccountId === destinationAccountId) {
    throw new Error('Source and destination accounts must differ.');
  }
}

export default function () {
  const idempotencyKey = `k6-${__VU}-${__ITER}-${Date.now()}-${Math.random()}`;
  const response = http.post(
    `${baseUrl}/api/v1/transactions/transfers`,
    JSON.stringify({ sourceAccountId, destinationAccountId, amountMinor: 100, currency: 'EUR', reference: 'controlled k6 performance test' }),
    { headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json', 'Idempotency-Key': idempotencyKey }, tags: { endpoint: 'transfer' } },
  );
  const accepted = check(response, {
    'transfer response is a documented business or success status': (r) => [200, 201, 202, 400, 403, 409, 422].includes(r.status),
  });
  failures.add(!accepted);
  latency.add(response.timings.duration);
  sleep(1);
}
