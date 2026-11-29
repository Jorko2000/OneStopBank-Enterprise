# Oracle integration adapter

Use Oracle JDBC (`ojdbc11`) through a dedicated Spring integration module when connecting to a bank/core-banking host. Keep it outside the ledger write path. Use read-only database users, wallet/TLS, bind variables, bounded connection pools and an outbox-driven reconciliation process. Connection string and credentials are injected from Vault/Secrets Manager; no credentials belong in source control.
