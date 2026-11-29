import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate, Trend } from 'k6/metrics';

const failures = new Rate('reliability_failures');
const latency = new Trend('reliability_request_duration_ms', true);
const base = __ENV.BASE_URL || 'http://localhost:8080';

export const options = {
  scenarios: {
    steady_state: {
      executor: 'constant-vus',
      vus: Number(__ENV.VUS || 10),
      duration: __ENV.DURATION || '10m',
      gracefulStop: '30s',
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<750', 'p(99)<1500'],
    reliability_failures: ['rate<0.01'],
  },
};

export default function () {
  const response = http.get(`${base}/actuator/health`, { timeout: '3s' });
  latency.add(response.timings.duration);
  const ok = check(response, {
    'health endpoint returns 200': (r) => r.status === 200,
    'health response is JSON': (r) => (r.headers['Content-Type'] || '').includes('application/json'),
  });
  failures.add(!ok);
  sleep(1);
}
