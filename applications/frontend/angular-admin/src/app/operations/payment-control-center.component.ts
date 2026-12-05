import { CommonModule, DatePipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  OperationsService,
  PaymentOpsItem,
  PaymentOpsSummary
} from './operations.service';

@Component({
  selector: 'osb-payment-control-center',
  standalone: true,
  imports: [CommonModule, FormsModule, DatePipe],
  template: `
    <main class="ops-shell">
      <header class="top">
        <div>
          <p class="eyebrow">ONESTOPBANK / PAYMENT OPERATIONS</p>
          <h1>Payment control center</h1>
          <p class="muted">
            Investigate payment execution, monitor service levels and initiate controlled recovery.
          </p>
        </div>
        <button (click)="refresh()" [disabled]="loading">Refresh data</button>
      </header>

      <div class="banner">
        OPERATOR CONTROL
        <span>All recovery actions require an audit reason and server-side authorization.</span>
      </div>

      <p class="error" *ngIf="error">{{ error }}</p>
      <p class="success" *ngIf="message">{{ message }}</p>

      <section class="metrics" *ngIf="summary as totals">
        <article><small>Total in scope</small><strong>{{ totals.total }}</strong></article>
        <article><small>In progress</small><strong>{{ totals.inProgress }}</strong></article>
        <article><small>Failed</small><strong>{{ totals.failed }}</strong></article>
        <article><small>SLA overdue</small><strong>{{ totals.overdue }}</strong></article>
      </section>

      <section class="panel">
        <div class="filters">
          <label>
            Search reference / payment ID
            <input [(ngModel)]="search" placeholder="Search payments" />
          </label>
          <label>
            Status
            <select [(ngModel)]="status">
              <option value="ALL">All statuses</option>
              <option value="CREATED">CREATED</option>
              <option value="RESERVED">RESERVED</option>
              <option value="DISPATCHED">DISPATCHED</option>
              <option value="SETTLED">SETTLED</option>
              <option value="FAILED">FAILED</option>
              <option value="REQUIRES_RECONCILIATION">REQUIRES_RECONCILIATION</option>
            </select>
          </label>
          <button class="secondary" (click)="loadPayments()" [disabled]="loading">
            Apply filters
          </button>
        </div>

        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Payment</th>
                <th>Amount</th>
                <th>Status</th>
                <th>Created</th>
                <th>Version</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              <tr *ngFor="let payment of payments">
                <td>
                  <b>{{ payment.reference }}</b>
                  <small>{{ payment.paymentId }}</small>
                </td>
                <td>{{ (payment.amountMinor / 100).toFixed(2) }} {{ payment.currency }}</td>
                <td>
                  <span class="pill" [class.bad]="payment.status === 'FAILED'">
                    {{ payment.status }}
                  </span>
                </td>
                <td>{{ payment.createdAt | date:'short' }}</td>
                <td>{{ payment.version }}</td>
                <td>
                  <button class="small" (click)="inspect(payment)">Investigate</button>
                </td>
              </tr>
              <tr *ngIf="!payments.length">
                <td colspan="6" class="empty">
                  {{ loading ? 'Loading payment queue…' : 'No payments match the selected filters.' }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <section class="panel detail" *ngIf="selected as payment">
        <div class="detail-head">
          <div>
            <p class="eyebrow">PAYMENT INVESTIGATION</p>
            <h2>{{ payment.reference }}</h2>
            <small>{{ payment.paymentId }}</small>
          </div>
          <button class="secondary" (click)="selected = null">Close</button>
        </div>

        <div class="facts">
          <span>Current status <b>{{ payment.status }}</b></span>
          <span>Amount <b>{{ (payment.amountMinor / 100).toFixed(2) }} {{ payment.currency }}</b></span>
          <span>Version <b>{{ payment.version }}</b></span>
        </div>

        <h3>Execution history</h3>
        <div class="event" *ngFor="let event of payment.events">
          <b>{{ event.eventType }}</b>
          <small>{{ event.occurredAt | date:'medium' }} · {{ event.actor }}</small>
          <p>{{ event.description }}</p>
        </div>
        <p class="muted" *ngIf="!payment.events?.length">No event history returned by the API.</p>

        <label>
          Operational reason
          <textarea
            [(ngModel)]="reason"
            maxlength="500"
            placeholder="Explain the investigation or recovery rationale"
          ></textarea>
        </label>
        <button
          class="danger"
          (click)="replay(payment)"
          [disabled]="busy || !reason.trim() || !canReplay(payment.status)"
        >
          Request controlled replay
        </button>
        <small class="muted">
          Replay is available only for failed or reconciliation-required payments. The API must
          enforce role permissions, approval policy and idempotency.
        </small>
      </section>
    </main>
  `,
  styles: [`
    :host{display:block;color:#182331;font:14px Inter,Arial,sans-serif}
    .ops-shell{max-width:1440px;margin:auto;padding:32px}
    .top,.detail-head{display:flex;justify-content:space-between;align-items:center;gap:20px}
    .eyebrow{font-size:11px;letter-spacing:1.4px;color:#60748a;font-weight:700}
    h1{font-size:30px;margin:5px 0}h2{margin:5px 0}
    .muted,small{color:#6b7c8f}
    .banner{margin:22px 0;padding:14px;background:#edf3f8;border-radius:8px;font-weight:700;font-size:11px;letter-spacing:.7px}
    .banner span{font-weight:400;letter-spacing:0;margin-left:12px}
    .metrics{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:14px;margin:18px 0}
    .metrics article,.panel{background:#fff;border:1px solid #e1e7ed;border-radius:10px;padding:20px}
    .metrics strong{display:block;font-size:27px;margin-top:9px}.metrics small{font-size:12px}
    .panel{margin:16px 0}
    .filters{display:flex;align-items:end;gap:14px;flex-wrap:wrap;margin-bottom:18px}
    label{display:grid;gap:7px;font-size:12px;font-weight:700;flex:1;min-width:190px}
    input,select,textarea{padding:11px;border:1px solid #cbd5df;border-radius:6px;font:inherit;background:#fff}
    button{background:#173f68;color:#fff;border:0;border-radius:6px;padding:11px 16px;cursor:pointer;font-weight:600}
    button:disabled{opacity:.5;cursor:not-allowed}
    .secondary{background:#eaf0f5;color:#29445f}.danger{background:#a33333}
    .small{padding:7px 10px;font-size:12px}
    .table-wrap{overflow:auto}table{border-collapse:collapse;width:100%;text-align:left}
    th,td{padding:13px 10px;border-bottom:1px solid #edf0f3;white-space:nowrap}
    th{font-size:11px;color:#65778a;text-transform:uppercase}
    td small{display:block;margin-top:4px}
    .pill{background:#e9f1f8;border-radius:20px;padding:5px 9px;font-size:11px}
    .pill.bad{background:#fbe9e8;color:#9a3030}
    .empty{text-align:center;padding:28px;color:#6b7c8f}
    .facts{display:flex;gap:25px;flex-wrap:wrap;padding:16px 0}
    .facts span{color:#6b7c8f}.facts b{display:block;color:#182331;margin-top:4px}
    .event{border-left:2px solid #b9c9d8;padding:4px 0 8px 14px;margin:12px 0}
    .event small{display:block;margin-top:4px}.detail textarea{min-height:75px}
    .detail>label{margin:18px 0}.error{color:#a33333}.success{color:#20734a}
    @media(max-width:700px){.ops-shell{padding:16px}.metrics{grid-template-columns:repeat(2,minmax(0,1fr))}.top{align-items:flex-start;flex-direction:column}}
  `]
})
export class PaymentControlCenterComponent implements OnInit {
  private readonly api = inject(OperationsService);

  payments: PaymentOpsItem[] = [];
  summary: PaymentOpsSummary | null = null;
  selected: PaymentOpsItem | null = null;
  search = '';
  status = 'ALL';
  reason = '';
  error = '';
  message = '';
  loading = false;
  busy = false;

  ngOnInit(): void {
    this.refresh();
  }

  refresh(): void {
    this.loadPayments();
    this.api.paymentOpsSummary()
      .then(result => this.summary = result)
      .catch(error => this.error = this.errorMessage(error));
  }

  loadPayments(): void {
    this.loading = true;
    this.error = '';
    this.api.paymentOpsQueue(this.status, this.search)
      .then(result => this.payments = result.content ?? [])
      .catch(error => this.error = this.errorMessage(error))
      .finally(() => this.loading = false);
  }

  inspect(payment: PaymentOpsItem): void {
    this.selected = payment;
    this.reason = '';
    this.api.paymentOpsDetail(payment.paymentId)
      .then(result => this.selected = result)
      .catch(error => this.error = this.errorMessage(error));
  }

  canReplay(status: string): boolean {
    return status === 'FAILED' || status === 'REQUIRES_RECONCILIATION';
  }

  replay(payment: PaymentOpsItem): void {
    const operationalReason = this.reason.trim();
    if (!operationalReason || !this.canReplay(payment.status)) return;

    this.busy = true;
    this.error = '';
    this.message = '';
    this.api.requestPaymentReplay(payment.paymentId, operationalReason, payment.version)
      .then(() => {
        this.message = 'Replay request submitted for authorization and processing.';
        this.reason = '';
        this.refresh();
      })
      .catch(error => this.error = this.errorMessage(error))
      .finally(() => this.busy = false);
  }

  private errorMessage(error: unknown): string {
    return error instanceof Error ? error.message : 'The payment operations request failed.';
  }
}
