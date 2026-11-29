const STREAM_ID_PATTERN = /^\d+-\d+$/;

export function isValidStreamId(value: string): boolean {
  return STREAM_ID_PATTERN.test(value);
}

/** Compare Redis Stream IDs numerically, not lexicographically. */
export function compareStreamIds(left: string, right: string): number {
  if (!isValidStreamId(left) || !isValidStreamId(right)) throw new Error('Invalid Redis Stream ID');
  const [leftMs, leftSequence] = left.split('-').map(Number);
  const [rightMs, rightSequence] = right.split('-').map(Number);
  if (leftMs !== rightMs) return leftMs < rightMs ? -1 : 1;
  if (leftSequence === rightSequence) return 0;
  return leftSequence < rightSequence ? -1 : 1;
}
