import { describe, expect, it } from 'vitest';
import { parseBearerToken } from '../src/auth/jwt.js';

describe('parseBearerToken', () => {
  it('extracts a bearer token case-insensitively', () => {
    expect(parseBearerToken('Bearer abc.def.ghi')).toBe('abc.def.ghi');
    expect(parseBearerToken('bearer token-value')).toBe('token-value');
  });
  it('rejects absent, malformed and multi-value headers', () => {
    expect(parseBearerToken(undefined)).toBeUndefined();
    expect(parseBearerToken('Basic abc')).toBeUndefined();
    expect(parseBearerToken('Bearer one two')).toBeUndefined();
    expect(parseBearerToken('Bearer')).toBeUndefined();
  });
});
