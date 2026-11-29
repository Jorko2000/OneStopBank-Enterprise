import type { Request, Response, NextFunction } from 'express';

type MetricKey = string;
const requests = new Map<MetricKey, number>();
const durations = new Map<MetricKey, number[]>();
const buckets = [0.005, 0.01, 0.025, 0.05, 0.1, 0.25, 0.5, 1, 2.5, 5, 10];
const safe = (value: string): string => value.replace(/[^a-zA-Z0-9_]/g, '_').slice(0, 100);
const labels = (method: string, route: string, status: number) => `${safe(method)}|${safe(route)}|${status}`;

export function requestMetrics(req: Request, res: Response, next: NextFunction): void {
  const started = process.hrtime.bigint();
  res.once('finish', () => {
    const route = req.route?.path ? `${req.baseUrl}${req.route.path}` : req.path;
    const key = labels(req.method, route, res.statusCode);
    requests.set(key, (requests.get(key) ?? 0) + 1);
    const elapsed = Number(process.hrtime.bigint() - started) / 1e9;
    const samples = durations.get(key) ?? [];
    samples.push(elapsed);
    if (samples.length > 5000) samples.shift();
    durations.set(key, samples);
  });
  next();
}

export function renderPrometheusMetrics(): string {
  const lines = [
    '# HELP onestopbank_http_requests_total Total HTTP requests handled by the Banking BFF.',
    '# TYPE onestopbank_http_requests_total counter'
  ];
  for (const [key, value] of requests) {
    const [method, route, status] = key.split('|');
    lines.push(`onestopbank_http_requests_total{method="${method}",route="${route}",status="${status}"} ${value}`);
  }
  lines.push('# HELP onestopbank_http_request_duration_seconds HTTP request duration in seconds.', '# TYPE onestopbank_http_request_duration_seconds histogram');
  for (const [key, samples] of durations) {
    const [method, route, status] = key.split('|');
    const base = `method="${method}",route="${route}",status="${status}"`;
    for (const bound of buckets) lines.push(`onestopbank_http_request_duration_seconds_bucket{${base},le="${bound}"} ${samples.filter(x => x <= bound).length}`);
    lines.push(`onestopbank_http_request_duration_seconds_bucket{${base},le="+Inf"} ${samples.length}`);
    lines.push(`onestopbank_http_request_duration_seconds_sum{${base}} ${samples.reduce((a, b) => a + b, 0)}`);
    lines.push(`onestopbank_http_request_duration_seconds_count{${base}} ${samples.length}`);
  }
  lines.push('# HELP onestopbank_bff_up Banking BFF process is up.', '# TYPE onestopbank_bff_up gauge', 'onestopbank_bff_up 1');
  return `${lines.join('\n')}\n`;
}
