import express from 'express';
import helmet from 'helmet';
import cors from 'cors';
import { pinoHttp } from 'pino-http';
import { z } from 'zod';
import { requireAuthentication, requireAnyRole } from './auth/jwt.js';
import { ingestBankingEvent, streamBankingEvents, configureDistributedEventBus } from './events/routes.js';
import { bankingEventHub } from './events/event-hub.js';
import { RedisEventBus } from './events/redis-event-bus.js';
import { requestMetrics, renderPrometheusMetrics } from './observability/metrics.js';
import { registerOpenBankingRoutes } from './open-banking/routes.js';

const app = express();

// Keep route parameters safe across Express type/runtime versions.
function singleRouteParam(value: string | string[] | undefined): string | undefined {
  return Array.isArray(value) ? value[0] : value;
}
const port = Number(process.env.PORT ?? 8091);
const allowedOrigins = (process.env.ALLOWED_ORIGINS ?? 'http://localhost:5173,http://localhost:5174,http://localhost:4200').split(',').map(x => x.trim());
app.disable('x-powered-by');
app.use(helmet());
app.use(cors({ origin(origin, callback) { if (!origin || allowedOrigins.includes(origin)) return callback(null, true); callback(new Error('Origin not allowed')); }, credentials: true }));
app.use(express.json({ limit: '32kb', verify: (req, _res, buffer) => { (req as express.Request & { rawBody?: Buffer }).rawBody = Buffer.from(buffer); } }));
app.use(pinoHttp());
app.use(requestMetrics);
app.get('/metrics', (_req, res) => { res.type('text/plain; version=0.0.4; charset=utf-8').send(renderPrometheusMetrics()); });
app.get('/health/live', (_req, res) => res.json({ status: 'UP', service: 'banking-bff' }));
let redisBus: RedisEventBus | undefined;
app.get('/health/ready', async (_req, res) => {
  const redisReady = redisBus ? await redisBus.healthCheck().catch(() => false) : false;
  const required = process.env.REDIS_REQUIRED === 'true';
  const ready = !required || redisReady;
  res.status(ready ? 200 : 503).json({ status: ready ? 'UP' : 'DEGRADED', redis: redisBus ? (redisReady ? 'UP' : 'DOWN') : 'DISABLED_PROCESS_LOCAL_MODE' });
});
app.get('/api/v1/events/stream', requireAuthentication, (req, res, next) => { void streamBankingEvents(req, res).catch(next); });
app.post('/internal/v1/events', ingestBankingEvent);
app.get('/api/v1/session', requireAuthentication, (req, res) => {
  res.json({ subject: req.user!.subject, username: req.user!.username ?? null, roles: req.user!.roles });
});
const transferSchema = z.object({ sourceAccountId: z.string().uuid(), destinationAccountId: z.string().uuid(), amountMinor: z.number().int().positive().max(100_000_000), currency: z.string().length(3), reference: z.string().max(120).optional() });
app.post('/api/v1/transfers/validate', requireAuthentication, (req, res) => {
  const parsed = transferSchema.safeParse(req.body);
  if (!parsed.success) return res.status(400).json({ code: 'VALIDATION_ERROR', details: parsed.error.flatten() });
  if (parsed.data.sourceAccountId === parsed.data.destinationAccountId) return res.status(422).json({ code: 'SAME_ACCOUNT_TRANSFER' });
  return res.status(200).json({ accepted: true, normalized: parsed.data, requestedBy: req.user!.subject, note: 'Validation only; this endpoint does not submit a payment.' });
});
app.get('/api/v1/operations/ping', requireAuthentication, requireAnyRole('ADMINISTRATOR', 'COMPLIANCE_OFFICER'), (_req, res) => res.json({ status: 'AUTHORIZED' }));
app.use('/api/v1/open-banking', requireAuthentication);
registerOpenBankingRoutes(app);

// A single authenticated gateway for the customer and operations frontends.
// Only named upstreams and conservative relative paths are accepted.
const upstreams: Record<string, string | undefined> = {
  accounts: process.env.ACCOUNTS_SERVICE_URL ?? 'http://localhost:8083',
  transactions: process.env.TRANSACTION_SERVICE_URL ?? 'http://localhost:8084',
  compliance: process.env.COMPLIANCE_SERVICE_URL ?? 'http://localhost:8087',
  analytics: process.env.ANALYTICS_SERVICE_URL ?? 'http://localhost:8090'
};
const operationsServices = new Set(['transactions', 'compliance', 'analytics']);
app.all('/api/v1/proxy/:service/*', requireAuthentication, async (req, res, next) => {
  try {
    const service = singleRouteParam(req.params.service) ?? '';
    const upstream = service ? upstreams[service] : undefined;
    const relativePath = singleRouteParam(req.params[0]) ?? '';
    if (!upstream || !/^[a-zA-Z0-9/_-]+$/.test(relativePath) || relativePath.split('/').some(part => part === '.' || part === '..')) {
      return res.status(404).json({ code: 'UPSTREAM_ROUTE_NOT_FOUND' });
    }
    if (operationsServices.has(service) && !req.user!.roles.some(role => ['ADMINISTRATOR', 'COMPLIANCE_OFFICER', 'OPERATIONS_ANALYST'].includes(role))) {
      return res.status(403).json({ code: 'INSUFFICIENT_ROLE' });
    }
    const target = new URL(`/${relativePath}`, upstream);
    target.search = new URL(req.originalUrl, 'http://bff.local').search;
    const headers = new Headers();
    const authorization = req.header('authorization');
    if (authorization) headers.set('authorization', authorization);
    const contentType = req.header('content-type');
    if (contentType) headers.set('content-type', contentType);
    const idempotencyKey = req.header('idempotency-key');
    if (idempotencyKey) headers.set('idempotency-key', idempotencyKey);
    const hasBody = !['GET', 'HEAD'].includes(req.method);
    const upstreamResponse = await fetch(target, {
      method: req.method,
      headers,
      body: hasBody ? JSON.stringify(req.body ?? {}) : undefined,
      signal: AbortSignal.timeout(10_000)
    });
    const payload = await upstreamResponse.arrayBuffer();
    res.status(upstreamResponse.status);
    const responseType = upstreamResponse.headers.get('content-type');
    if (responseType) res.setHeader('content-type', responseType);
    res.send(Buffer.from(payload));
  } catch (error) {
    next(error);
  }
});
app.use((error: unknown, _req: express.Request, res: express.Response, _next: express.NextFunction) => {
  const message = error instanceof Error ? error.message : 'Unexpected error';
  res.status(message === 'Origin not allowed' ? 403 : 500).json({ code: 'REQUEST_FAILED', message });
});
async function start(): Promise<void> {
  const redisUrl = process.env.REDIS_URL;
  if (redisUrl) {
    redisBus = new RedisEventBus(redisUrl);
    await redisBus.connect((event, streamId) => bankingEventHub.publish({ ...event, streamId }));
    configureDistributedEventBus(redisBus);
    console.log('Redis distributed event bus connected');
  } else if (process.env.REDIS_REQUIRED === 'true') {
    throw new Error('REDIS_URL is required when REDIS_REQUIRED=true');
  }
  const server = app.listen(port, '0.0.0.0', () => console.log(`banking-bff listening on ${port}`));
  const shutdown = async () => {
    server.close();
    if (redisBus) await redisBus.close();
    process.exit(0);
  };
  process.once('SIGTERM', shutdown);
  process.once('SIGINT', shutdown);
}
start().catch((error) => { console.error('Banking BFF startup failed', error); process.exit(1); });
