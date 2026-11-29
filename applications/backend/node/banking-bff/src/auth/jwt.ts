import type { NextFunction, Request, Response } from 'express';
import { createRemoteJWKSet, jwtVerify, type JWTPayload } from 'jose';

export interface AuthenticatedUser {
  subject: string;
  username?: string;
  roles: string[];
  claims: JWTPayload;
}

declare global {
  namespace Express {
    interface Request { user?: AuthenticatedUser }
  }
}

export function parseBearerToken(header: string | undefined): string | undefined {
  if (!header) return undefined;
  const match = /^Bearer\s+([^\s]+)$/i.exec(header.trim());
  return match?.[1];
}

function authConfiguration() {
  const issuer = process.env.OIDC_ISSUER;
  const audience = process.env.OIDC_AUDIENCE;
  if (!issuer || !audience) return undefined;
  const jwksUrl = new URL(`${issuer.replace(/\/$/, '')}/protocol/openid-connect/certs`);
  return { issuer, audience, jwks: createRemoteJWKSet(jwksUrl) };
}

let cachedConfiguration: ReturnType<typeof authConfiguration>;
let configurationLoaded = false;
function getConfiguration() {
  if (!configurationLoaded) {
    cachedConfiguration = authConfiguration();
    configurationLoaded = true;
  }
  return cachedConfiguration;
}

export async function requireAuthentication(req: Request, res: Response, next: NextFunction) {
  const token = parseBearerToken(req.header('authorization'));
  if (!token) return res.status(401).json({ code: 'UNAUTHENTICATED', message: 'A valid bearer token is required.' });
  const config = getConfiguration();
  if (!config) return res.status(503).json({ code: 'AUTH_NOT_CONFIGURED', message: 'OIDC issuer and audience must be configured.' });
  try {
    const { payload } = await jwtVerify(token, config.jwks, { issuer: config.issuer, audience: config.audience });
    if (!payload.sub) return res.status(401).json({ code: 'INVALID_TOKEN', message: 'Token subject is missing.' });
    const realmRoles = (payload.realm_access as { roles?: unknown } | undefined)?.roles;
    const roles = Array.isArray(realmRoles) ? realmRoles.filter((role): role is string => typeof role === 'string') : [];
    req.user = { subject: payload.sub, username: typeof payload.preferred_username === 'string' ? payload.preferred_username : undefined, roles, claims: payload };
    return next();
  } catch {
    return res.status(401).json({ code: 'INVALID_TOKEN', message: 'The bearer token is invalid or expired.' });
  }
}

export function requireAnyRole(...allowed: string[]) {
  return (req: Request, res: Response, next: NextFunction) => {
    if (!req.user) return res.status(401).json({ code: 'UNAUTHENTICATED' });
    if (!allowed.some(role => req.user!.roles.includes(role))) return res.status(403).json({ code: 'FORBIDDEN', message: 'Your account does not have the required role.' });
    return next();
  };
}
