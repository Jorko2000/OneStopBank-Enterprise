import http from 'k6/http';
import { check, sleep } from 'k6';

const baseUrl = __ENV.BFF_BASE_URL || 'http://localhost:8091';
export const options = {
  scenarios: { steady_state: { executor: 'constant-vus', vus: Number(__ENV.VUS || 10), duration: __ENV.DURATION || '30m' } },
  thresholds: { http_req_failed: ['rate<0.01'], http_req_duration: ['p(95)<1000'] },
};
export default function () {
  const response = http.get(`${baseUrl}/health/live`);
  check(response, { 'BFF remains healthy during soak': (r) => r.status >= 200 && r.status < 300 });
  sleep(1);
}
