import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  vus: 5,
  duration: '30s',
  thresholds: { http_req_failed: ['rate<0.05'], http_req_duration: ['p(95)<1000'] }
};

const base = __ENV.BFF_URL || 'http://localhost:8091';
export default function () {
  const health = http.get(`${base}/health/live`);
  check(health, { 'BFF liveness is 200': r => r.status === 200 });
  const metrics = http.get(`${base}/metrics`);
  check(metrics, {
    'Prometheus metrics endpoint is 200': r => r.status === 200,
    'request metric family is exported': r => r.body.includes('onestopbank_http_requests_total')
  });
  sleep(1);
}
