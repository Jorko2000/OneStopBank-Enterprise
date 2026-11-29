import { describe, expect, it } from 'vitest';
import { compareStreamIds, isValidStreamId } from '../src/events/stream-cursor.js';

describe('Redis Stream cursor helpers', () => {
  it('accepts Redis stream IDs and rejects malformed cursors', () => {
    expect(isValidStreamId('1732900000000-12')).toBe(true);
    expect(isValidStreamId('not-a-cursor')).toBe(false);
    expect(isValidStreamId('1732900000000')).toBe(false);
  });

  it('compares stream ID components numerically', () => {
    expect(compareStreamIds('9-0', '10-0')).toBe(-1);
    expect(compareStreamIds('10-2', '10-11')).toBe(-1);
    expect(compareStreamIds('10-11', '10-11')).toBe(0);
    expect(compareStreamIds('11-0', '10-99')).toBe(1);
  });

  it('rejects malformed IDs instead of silently ordering them', () => {
    expect(() => compareStreamIds('bad', '1-0')).toThrow('Invalid Redis Stream ID');
  });
});
