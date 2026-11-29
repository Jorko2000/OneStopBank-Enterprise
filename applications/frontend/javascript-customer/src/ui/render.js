import { formatMoney } from '../domain/money.js';

const transactions = [
  { merchant: 'Nord Coffee Roasters', category: 'Food & drink', date: 'Today · 09:42', amount: -850, currency: 'EUR', icon: '☕' },
  { merchant: 'Monthly salary', category: 'Income', date: 'Yesterday · 08:15', amount: 325000, currency: 'EUR', icon: '↙' },
  { merchant: 'Metro Transport', category: 'Travel', date: '28 Nov · 18:30', amount: -320, currency: 'EUR', icon: '🚇' },
  { merchant: 'Market Place', category: 'Groceries', date: '27 Nov · 16:04', amount: -6425, currency: 'EUR', icon: '🛍' }
];

export function renderTransactions(container) {
  container.replaceChildren();
  for (const transaction of transactions) {
    const row = document.createElement('article'); row.className = 'transaction-row';
    const icon = document.createElement('span'); icon.className = 'transaction-icon'; icon.textContent = transaction.icon;
    const details = document.createElement('div'); details.className = 'transaction-details';
    const merchant = document.createElement('strong'); merchant.textContent = transaction.merchant;
    const meta = document.createElement('small'); meta.textContent = `${transaction.category} · ${transaction.date}`;
    details.append(merchant, meta);
    const amount = document.createElement('strong'); amount.className = transaction.amount > 0 ? 'positive amount' : 'amount';
    amount.textContent = `${transaction.amount > 0 ? '+' : '−'}${formatMoney(Math.abs(transaction.amount), transaction.currency)}`;
    row.append(icon, details, amount); container.append(row);
  }
}

export function showResult(element, { success, message, detail = '' }) {
  element.hidden = false; element.className = `result-box ${success ? 'success' : 'error'}`;
  element.replaceChildren();
  const title = document.createElement('strong'); title.textContent = message;
  const description = document.createElement('span'); description.textContent = detail;
  element.append(title, description);
}
