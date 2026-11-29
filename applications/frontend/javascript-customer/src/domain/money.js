/** Convert a decimal major-unit amount to integer minor units without float drift. */
export function toMinorUnits(amount) {
  const value = Number(amount);
  if (!Number.isFinite(value) || value <= 0) throw new RangeError('Amount must be a positive finite number.');
  const minor = Math.round((value + Number.EPSILON) * 100);
  if (!Number.isSafeInteger(minor)) throw new RangeError('Amount is outside the supported range.');
  return minor;
}

export function formatMoney(minorUnits, currency = 'EUR', locale = 'en-IE') {
  if (!Number.isSafeInteger(minorUnits)) throw new TypeError('Money must be represented as integer minor units.');
  return new Intl.NumberFormat(locale, { style: 'currency', currency }).format(minorUnits / 100);
}
