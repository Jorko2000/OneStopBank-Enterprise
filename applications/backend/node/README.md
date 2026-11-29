# Node.js / TypeScript integration layer

`banking-bff` is a small edge/BFF example for request shaping, CORS allowlisting, Helmet headers, structured HTTP logging and Zod validation. It deliberately exposes a validation endpoint only; it does **not** bypass Keycloak or replace the Java transaction service. Before exposing business routes, add JWT verification (issuer, audience, signature and expiry), propagate a verified principal, and forward an idempotency key.

Run: `cd applications/backend/node/banking-bff && npm install && npm run dev` (port 8091).
