const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;
const CURRENCIES = new Set(['EUR', 'USD', 'GBP']);

/** Client-side guardrails improve UX; the server remains authoritative. */
export function validateTransferInput(input) {
  const errors = {};
  if (!UUID.test(input.sourceAccountId ?? '')) errors.sourceAccountId = 'Enter a valid source account identifier.';
  if (!UUID.test(input.destinationAccountId ?? '')) errors.destinationAccountId = 'Enter a valid destination account identifier.';
  if (input.sourceAccountId && input.sourceAccountId === input.destinationAccountId) errors.destinationAccountId = 'Source and destination accounts must differ.';
  const amount = Number(input.amount);
  if (!Number.isFinite(amount) || amount <= 0 || amount > 1_000_000) errors.amount = 'Enter an amount greater than zero and no more than 1,000,000.';
  if (!CURRENCIES.has(input.currency)) errors.currency = 'Choose a supported currency.';
  if ((input.reference ?? '').length > 120) errors.reference = 'Reference must be 120 characters or fewer.';
  return { valid: Object.keys(errors).length === 0, errors };
}
