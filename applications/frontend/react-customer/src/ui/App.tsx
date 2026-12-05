import { useEffect, useState } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { connectBankingEvents } from '../events/banking-events';
import { identity, initializeIdentity } from '../auth/keycloak';
import { getMyAccounts, type BankAccount } from '../api/accounts';
import { createTransfer, getHistory, type TransactionHistoryItem } from '../api/banking';

type AuthState = 'signed-out' | 'signed-in';

export default function App() {
  const queryClient = useQueryClient();
  const [liveStatus, setLiveStatus] = useState<'connecting' | 'connected' | 'disconnected'>('connecting');
  // Render the public landing page immediately; identity is checked in the background.
  const [authState, setAuthState] = useState<AuthState>('signed-out');
  const [identityMessage, setIdentityMessage] = useState('');
  const [loginBusy, setLoginBusy] = useState(false);
  const [username, setUsername] = useState('Customer');
  const [accounts, setAccounts] = useState<BankAccount[]>([]);
  const [accountMessage, setAccountMessage] = useState('Loading your accounts…');
  const [selectedAccount, setSelectedAccount] = useState('');
  const [history, setHistory] = useState<TransactionHistoryItem[]>([]);
  const [historyMessage, setHistoryMessage] = useState('');
  const [destination, setDestination] = useState('');
  const [amount, setAmount] = useState('');
  const [reference, setReference] = useState('');
  const [transferMessage, setTransferMessage] = useState('');
  const [busy, setBusy] = useState(false);
  const [refreshing, setRefreshing] = useState(false);
  const [historyFilter, setHistoryFilter] = useState<'ALL' | 'CREDIT' | 'DEBIT'>('ALL');
  const [historySearch, setHistorySearch] = useState('');

  useEffect(() => {
    let active = true;
    initializeIdentity()
      .then((authenticated) => {
        if (!active) return;
        setAuthState(authenticated ? 'signed-in' : 'signed-out');
        setIdentityMessage('');
        if (authenticated) {
          setUsername(identity.username);
          getMyAccounts().then((items) => {
            if (!active) return;
            setAccounts(items);
            setSelectedAccount(items[0]?.accountId ?? '');
            setAccountMessage(items.length ? '' : 'No accounts are linked to this customer yet.');
            if (items[0]) loadHistory(items[0].accountId);
          }).catch((error: unknown) => {
            if (!active) return;
            setAccountMessage(error instanceof Error ? error.message : 'Unable to load accounts.');
          });
        }
      })
      .catch((error: unknown) => {
        // Keycloak being offline must not prevent the public demo page from rendering.
        console.warn('Keycloak is not available during the initial session check.', error);
        if (active) {
          setAuthState('signed-out');
          setIdentityMessage('Sign-in is temporarily unavailable. Start the local Keycloak service at http://localhost:8180, then try again.');
        }
      });
    return () => { active = false; };
  }, []);

  async function signIn(): Promise<void> {
    setLoginBusy(true);
    setIdentityMessage('');
    try {
      await identity.login();
    } catch (error) {
      setIdentityMessage(error instanceof Error
        ? `Could not connect to Keycloak: ${error.message}`
        : 'Could not connect to Keycloak. Check that the local identity service is running.');
    } finally {
      setLoginBusy(false);
    }
  }

  useEffect(() => {
    if (authState !== 'signed-in') return;
    let stop: (() => void) | undefined;
    let active = true;
    connectBankingEvents(
      () => identity.accessToken(),
      (event) => {
        void queryClient.invalidateQueries({ queryKey: ['accounts'] });
        void queryClient.invalidateQueries({ queryKey: ['transactions'] });
        if (event.eventType === 'TRANSACTION_STATUS_CHANGED' || event.eventType === 'PAYMENT_POSTED') {
          if (selectedAccount) void loadHistory(selectedAccount);
        }
      },
      (status) => setLiveStatus(status)
    ).then((close) => { if (active) stop = close; else close(); }).catch(() => setLiveStatus('disconnected'));
    return () => { active = false; stop?.(); };
  }, [authState, selectedAccount, queryClient]);

  async function refreshDashboard(): Promise<void> {
    setRefreshing(true);
    try {
      const items = await getMyAccounts();
      setAccounts(items);
      const nextAccount = items.some((item) => item.accountId === selectedAccount) ? selectedAccount : (items[0]?.accountId ?? '');
      setSelectedAccount(nextAccount);
      setAccountMessage(items.length ? '' : 'No accounts are linked to this customer yet.');
      if (nextAccount) await loadHistory(nextAccount);
    } catch (error) {
      setAccountMessage(error instanceof Error ? error.message : 'Unable to refresh accounts.');
    } finally {
      setRefreshing(false);
    }
  }

  const filteredHistory = history.filter((item) =>
    (historyFilter === 'ALL' || item.direction === historyFilter) &&
    `${item.reference} ${item.transactionId} ${item.status}`.toLowerCase().includes(historySearch.toLowerCase())
  );

  function exportHistory(): void {
    const escapeCsv = (value: string) => `"${value.replaceAll('"', '""')}"`;
    const rows = [['Transaction ID','Reference','Direction','Amount minor','Currency','Status','Created at'],
      ...filteredHistory.map((item) => [item.transactionId,item.reference,item.direction,String(item.amountMinor),item.currency,item.status,item.createdAt])];
    const csv = rows.map((row) => row.map(escapeCsv).join(',')).join('\r\n');
    const url = URL.createObjectURL(new Blob([csv], { type: 'text/csv;charset=utf-8' }));
    const link = document.createElement('a');
    link.href = url; link.download = 'onestopbank-transactions.csv'; link.click(); URL.revokeObjectURL(url);
  }

  async function loadHistory(accountId: string): Promise<void> {
    setHistoryMessage('Loading transaction history…');
    try {
      const result = await getHistory(accountId);
      setHistory(result.content);
      setHistoryMessage(result.totalElements ? `${result.totalElements} transaction(s)` : 'No transactions yet.');
    } catch (error) {
      setHistoryMessage(error instanceof Error ? error.message : 'Unable to load history.');
    }
  }

  async function submitTransfer(event: React.FormEvent<HTMLFormElement>): Promise<void> {
    event.preventDefault();
    if (!selectedAccount || !destination || !amount) return;
    const selected = accounts.find((account) => account.accountId === selectedAccount);
    if (!selected) return;
    const parsed = Number(amount);
    if (!Number.isFinite(parsed) || parsed <= 0 || !Number.isSafeInteger(Math.round(parsed * 100))) {
      setTransferMessage('Enter a valid positive amount.');
      return;
    }
    setBusy(true);
    setTransferMessage('');
    try {
      const result = await createTransfer({
        sourceAccountId: selectedAccount,
        destinationAccountId: destination.trim(),
        amountMinor: Math.round(parsed * 100),
        currency: selected.currency,
        reference: reference.trim()
      });
      setTransferMessage(`Transfer request ${result.status.toLowerCase()}. Reference: ${result.transactionId}`);
      await loadHistory(selectedAccount);
    } catch (error) {
      setTransferMessage(error instanceof Error ? error.message : 'Transfer could not be submitted.');
    } finally {
      setBusy(false);
    }
  }

  if (authState === 'signed-out') return (
    <main className="welcome">
      <nav><div className="brand"><span>O</span> OneStopBank</div><span className="secure">SECURE DIGITAL BANKING</span></nav>
      <section className="hero">
        <div className="hero-copy"><p className="eyebrow">BANKING, WITHOUT THE FRICTION</p><h1>Your money.<br/><em>Your direction.</em></h1>
          <p className="lead">A clear view of your everyday finances, with secure access and the tools to stay in control.</p>
          <button onClick={() => void signIn()} disabled={loginBusy}>{loginBusy ? 'Connecting…' : 'Sign in securely'} <span>↗</span></button>
          <small>Identity protected by OpenID Connect · PKCE</small>
          {identityMessage && <p className="form-message" role="status">{identityMessage}</p>}
        </div>
        <div className="preview"><div className="preview-top"><span>ACCOUNT OVERVIEW</span><span className="dot">● SECURE</span></div><p className="muted">Total balance</p><h2>€ 8,420.50</h2><div className="chart"><i/><i/><i/><i/><i/><i/><i/><i/><i/><i/><i/><i/></div><div className="preview-foot"><span>Monthly overview</span><b>Illustrative preview</b></div></div>
      </section>
      <footer>OneStopBank · Demonstration interface · No real financial data</footer>
    </main>
  );

  return (
    <main className="customer-app">
      <nav><div className="brand"><span>O</span> OneStopBank</div><div className="user"><span className={`live-indicator ${liveStatus}`} title={`Live updates ${liveStatus}`}>● {liveStatus === 'connected' ? 'LIVE' : liveStatus.toUpperCase()}</span><span>Welcome, {username}</span><button className="outline" onClick={() => identity.logout()}>Sign out</button></div></nav>
      <section className="welcome-back"><div><p className="eyebrow">YOUR FINANCIAL SPACE</p><h1>Good to see you, {username}.</h1><p>Your secure customer portal is ready.</p></div><button className="outline refresh-button" onClick={() => void refreshDashboard()} disabled={refreshing}>{refreshing ? 'Refreshing…' : '↻ Refresh data'}</button></section>
      <section className="account-card"><div><p className="eyebrow">YOUR ACCOUNTS</p><h2>{accounts.length ? accounts.length : '—'}</h2><small>{accountMessage || 'Accounts retrieved from the secured ledger API.'}</small></div><span className="account-icon">€</span></section>
      {accounts.length > 0 && <section className="quick-actions" id="accounts"><h2>Account balances</h2><div className="action-grid">{accounts.map((account) => <article key={account.accountId}><b>{account.currency} account</b><strong>{(account.balanceMinor / 100).toLocaleString(undefined, { style: 'currency', currency: account.currency })}</strong><small>{account.status} · {account.accountId}</small></article>)}</div></section>}
      {accounts.length > 0 && <><nav className="section-nav" aria-label="Customer banking sections"><a href="#accounts">Accounts</a><a href="#transfer">Make a transfer</a><a href="#activity">Activity</a></nav><section className="banking-grid">
        <section className="surface" id="transfer">
          <p className="eyebrow">PAYMENTS</p><h2>Make a transfer</h2>
          <form onSubmit={submitTransfer} className="transfer-form">
            <label>From account<select value={selectedAccount} onChange={(event) => { setSelectedAccount(event.target.value); void loadHistory(event.target.value); }} required>{accounts.map((account) => <option key={account.accountId} value={account.accountId}>{account.currency} · {account.accountId.slice(0, 8)}</option>)}</select></label>
            <label>Recipient account ID<input value={destination} onChange={(event) => setDestination(event.target.value)} placeholder="Destination account UUID" required /></label>
            <label>Amount ({accounts.find((a) => a.accountId === selectedAccount)?.currency ?? 'currency'})<input type="number" min="0.01" step="0.01" value={amount} onChange={(event) => setAmount(event.target.value)} placeholder="0.00" required /></label>
            <label>Payment reference<input value={reference} onChange={(event) => setReference(event.target.value)} maxLength={120} placeholder="e.g. Rent November" /></label>
            <button disabled={busy}>{busy ? 'Submitting…' : 'Submit transfer request'}</button>
            {transferMessage && <p className="form-message" role="status">{transferMessage}</p>}
          </form>
        </section>
        <section className="surface" id="activity">
          <div className="history-head"><div><p className="eyebrow">ACCOUNT ACTIVITY</p><h2>Recent transactions</h2></div><button className="outline export-button" onClick={exportHistory} disabled={!filteredHistory.length}>Export CSV</button></div>
          <div className="history-tools"><label className="sr-only" htmlFor="history-search">Search transactions</label><input id="history-search" value={historySearch} onChange={(event) => setHistorySearch(event.target.value)} placeholder="Search reference or status"/><label className="sr-only" htmlFor="history-filter">Filter transaction direction</label><select id="history-filter" value={historyFilter} onChange={(event) => setHistoryFilter(event.target.value as 'ALL' | 'CREDIT' | 'DEBIT')}><option value="ALL">All activity</option><option value="CREDIT">Money in</option><option value="DEBIT">Money out</option></select></div>
          <p className="history-count">{historyMessage} · Showing {filteredHistory.length}</p>
          {filteredHistory.length ? filteredHistory.map((item) => <div className="history-row" key={item.transactionId}><div><b>{item.reference || 'Transfer'}</b><small>{new Date(item.createdAt).toLocaleString()} · {item.status}</small></div><strong className={item.direction === 'CREDIT' ? 'credit' : 'debit'}>{item.direction === 'CREDIT' ? '+' : '−'}{(item.amountMinor / 100).toFixed(2)} {item.currency}</strong></div>) : <p className="empty">{history.length ? 'No transactions match your filters.' : (historyMessage || 'No activity to display.')}</p>}
        </section>
      </section></>}
      <p className="disclaimer">Transfer requests are authenticated and checked against source-account ownership. Review your recipient details carefully. This portfolio application is not connected to a payment network.</p>
    </main>
  );
}
