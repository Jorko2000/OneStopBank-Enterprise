import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate, Trend } from 'k6/metrics';

const failures = new Rate('banking_api_failures');
const apiLatency = new Trend('banking_api_latency', true);
const baseUrl = __ENV.BFF_BASE_URL || 'http://localhost:8091';
const token = __ENV.ACCESS_TOKEN || '';

export const options = {
  scenarios: {
    ramping_load: {
      executor: 'ramping-vus',
      startVUs: 1,
      stages: [
        { duration: '2m', target: 10 },
        { duration: '3m', target: 25 },
        { duration: '3m', target: 50 },
        { duration: '2m', target: 0 },
      ],
      gracefulRampDown: '30s',
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.02'],
    http_req_duration: ['p(95)<800', 'p(99)<1500'],
    banking_api_failures: ['rate<0.02'],
    banking_api_latency: ['p(95)<800'],
  },
};

export default function () {
  const headers = token ? { Authorization: `Bearer ${token}` } : {};
  const response = http.get(`${baseUrl}/health/live`, { headers, tags: { endpoint: 'live' } });
  const ok = check(response, {
    'health endpoint returns 2xx': (r) => r.status >= 200 && r.status < 300,
    'health endpoint responds under 500ms': (r) => r.timings.duration < 500,
  });
  failures.add(!ok);
  apiLatency.add(response.timings.duration);
  sleep(1);
}
