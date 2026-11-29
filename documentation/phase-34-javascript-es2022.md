# Phase 34 — JavaScript ES2022 customer application

## Objective

Add a first-class JavaScript implementation to the polyglot portfolio rather than relying exclusively on TypeScript. The new application complements the React/TypeScript customer portal and Angular operations console.

## Implemented

- Standalone Vite application using native JavaScript ES modules (no TypeScript source in this app).
- Banking overview with responsive layout, illustrative account metrics and recent activity.
- Accessible transfer-validation form integrated with the existing Node.js BFF.
- Fetch-based API client with request timeout, typed error handling and configurable BFF URL.
- Domain utilities for integer minor-unit money representation, currency formatting and transfer input guardrails.
- Safe DOM rendering with `textContent` and DOM nodes rather than interpolating untrusted data into HTML.
- Dependency-free unit and API-client tests using Node.js `node:test`.

## Run locally

```bash
cd applications/frontend/javascript-customer
npm install
npm run dev
```

In another terminal, start the BFF:

```bash
cd applications/backend/node/banking-bff
npm install
npm run dev
```

The JavaScript app defaults to `http://localhost:8090` for the BFF. Configure `VITE_BANKING_BFF_URL` to override it. Run `npm test` for the JavaScript test suite and `npm run build` for the production bundle.

## Verification

The JavaScript unit suite passed in the project-generation environment. It covers money conversion, formatting, valid and invalid transfer data, API request serialization, HTTP error mapping and network failure handling. A Vite production build and browser E2E run were not performed because dependencies were not installed in this generation step.

## Security and scope

The UI uses sample balances and transactions only. Client-side validation is not a security boundary. The BFF's transfer route validates data and returns a validation response; it does not execute a transfer. Before using real customer information, the application must be integrated with the approved OIDC flow and the BFF/API gateway must validate JWTs and enforce authorization. No tokens are placed in local storage by this app.
