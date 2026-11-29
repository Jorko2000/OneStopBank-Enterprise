import './styles.css';
import { BankingClient, BankingApiError } from './api/banking-client.js';
import { identity } from './auth.js';
import { validateTransferInput } from './domain/transfer.js';
import { renderTransactions, showResult } from './ui/render.js';
import { connectBankingEvents } from './events/banking-events.js';

const api = new BankingClient({ baseUrl: import.meta.env?.VITE_BANKING_BFF_URL || 'http://localhost:8091', tokenProvider: () => identity.accessToken() });
const $ = (selector) => document.querySelector(selector);

$('#today-label').textContent = new Intl.DateTimeFormat(undefined, { dateStyle: 'full' }).format(new Date());
renderTransactions($('#transaction-list'));

async function checkApi() {
  const status = $('#api-status');
  try { const result = await api.health(); status.textContent = `${result.service ?? 'Banking API'} · ${result.status}`; status.className = 'api-status online'; }
  catch { status.textContent = 'API offline · demo mode'; status.className = 'api-status offline'; }
}
checkApi();

const loginButton = $('#login-button');
const logoutButton = $('#logout-button');
const avatar = $('#user-avatar');
function renderIdentity() {
  loginButton.hidden = identity.authenticated;
  logoutButton.hidden = !identity.authenticated;
  avatar.textContent = identity.authenticated ? identity.username.slice(0, 2).toUpperCase() : 'CU';
  document.querySelector('.topbar h1').textContent = identity.authenticated ? `Welcome, ${identity.username}` : 'Welcome to OneStopBank';
}
loginButton.addEventListener('click', () => identity.login());
logoutButton.addEventListener('click', () => { liveConnection?.close(); identity.logout(); });
let liveConnection;
identity.initialize().then(async () => {
  renderIdentity();
  if (identity.authenticated) {
    liveConnection = connectBankingEvents({ baseUrl: import.meta.env?.VITE_BANKING_BFF_URL || 'http://localhost:8091', tokenProvider: () => identity.accessToken(), onStatus: (status) => { const node = $('#api-status'); if (node) node.dataset.live = status; }, onEvent: (event) => { const node = $('#api-status'); if (node) node.textContent = `API online · ${event.eventType.replaceAll('_', ' ').toLowerCase()}`; } });
    try { const session = await api.session(); avatar.title = `Roles: ${(session.roles || []).join(', ') || 'Customer'}`; }
    catch (error) { showResult($('#transfer-result'), { success: false, message: 'Session verification failed.', detail: error.message }); }
  }
}).catch(() => { renderIdentity(); });

$('#transfer-form').addEventListener('submit', async (event) => {
  event.preventDefault();
  const form = event.currentTarget;
  const input = Object.fromEntries(new FormData(form).entries());
  const validation = validateTransferInput(input);
  const result = $('#transfer-result');
  if (!validation.valid) {
    showResult(result, { success: false, message: 'Please review the transfer details.', detail: Object.values(validation.errors).join(' ') });
    return;
  }
  const button = $('#validate-button'); button.disabled = true; button.textContent = 'Validating…';
  try {
    const response = await api.validateTransfer(input);
    showResult(result, { success: true, message: 'Transfer details validated.', detail: `${response.note} Amount: ${input.amount} ${input.currency}.` });
  } catch (error) {
    const message = error instanceof BankingApiError ? error.message : 'Unexpected validation error.';
    showResult(result, { success: false, message: 'Validation could not be completed.', detail: message });
  } finally { button.disabled = false; button.innerHTML = 'Validate transfer <span>→</span>'; }
});

for (const link of document.querySelectorAll('.nav-link')) {
  link.addEventListener('click', () => {
    document.querySelectorAll('.nav-link').forEach((item) => item.classList.remove('active'));
    link.classList.add('active');
  });
}
