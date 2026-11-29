-- Oracle adapter contract example. Run with a dedicated read-only service account.
-- Never write ledger balances directly through this integration.
SELECT ACCOUNT_ID, CUSTOMER_ID, CURRENCY_CODE, ACCOUNT_STATUS
FROM CORE_BANKING.ACCOUNT_MASTER
WHERE CUSTOMER_ID = :customer_id AND ACCOUNT_STATUS = 'ACTIVE';
