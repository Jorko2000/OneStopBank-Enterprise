import { Component, inject, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { KeycloakService } from '../auth/keycloak.service';
import { OperationsService, ReviewItem, RiskAnalytics, RiskCaseFile } from '../operations/operations.service';
import { BankingEventsService } from '../realtime/banking-events.service';
import { Subscription } from 'rxjs';

@Component({
  standalone: true,
  selector: 'osb-dashboard',
  imports: [CommonModule, FormsModule],
  template: `
    <main class="shell">
      <aside class="sidebar">
        <div class="brand"><span>O</span><strong>OneStopBank</strong></div>
        <p class="nav-label">WORKSPACE</p>
        <a [class.active]="section==='overview'" (click)="section='overview'">Overview</a>
        <a href="/payment-operations">Payment control center</a>
        <a [class.active]="section==='risk'" (click)="section='risk'; loadRisk()">Risk reviews</a>
        <a [class.active]="section==='analytics'" (click)="section='analytics'; loadAnalytics()">Risk analytics</a>
        <a [class.active]="section==='recovery'" (click)="section='recovery'; loadRecovery()">Posting recovery</a>
        <a [class.active]="section==='audit'" (click)="section='audit'; loadAudit()">Audit trail</a>
        <a *ngIf="auth.hasRole('COMPLIANCE_OFFICER') || auth.hasRole('ADMINISTRATOR')" href="/compliance">AML & KYC</a>
        <div class="side-foot">Enterprise banking platform<br>Operations console</div>
      </aside>
      <section class="content">
        <header><div><p class="eyebrow">OPERATIONS / {{ section | uppercase }}</p><h1>Good day, {{ username }}</h1></div><button class="secondary" (click)="logout()">Sign out</button></header>
        <div class="notice">CONTROLLED DEMO <span>Actions are recorded; approved transfers still require the posting workflow.</span><span class="live-pill">{{ liveStatus }}</span></div>
        <section *ngIf="section==='overview'" class="metrics">
          <article><p>Pending risk reviews</p><strong>{{ reviews.length }}</strong><small>Live queue count from transaction service</small></article>
          <article><p>Operator identity</p><strong class="identity">{{ username }}</strong><small>Authenticated by Keycloak</small></article>
          <article><p>Access profile</p><strong class="identity">{{ roles }}</strong><small>Realm roles from access token</small></article>
        </section>
        <section *ngIf="section==='overview'" class="panel">
          <div class="panel-head"><div><p class="eyebrow">CONTROL CENTER</p><h2>Operational work queues</h2></div><span class="status">CONNECTED API</span></div>
          <div class="queue"><div><b>Risk review queue</b><small>Transfers requiring analyst attention</small></div><strong>{{ reviews.length }} <small>items</small></strong></div>
          <button (click)="section='risk'; loadRisk()">Open risk queue</button>
        </section>

        <section *ngIf="section==='risk'" class="panel">
          <div class="panel-head"><div><p class="eyebrow">TRANSACTION CONTROL</p><h2>Manual risk reviews</h2></div><button class="secondary" (click)="loadRisk()">Refresh</button></div>
          <p class="message" *ngIf="message">{{ message }}</p>
          <div *ngIf="!reviews.length && !loading" class="empty">No transfers currently require manual review.</div>
          <article class="review-card" *ngFor="let item of reviews">
            <div class="review-top"><div><b>{{ item.reference }}</b><small>{{ item.transactionId }}</small></div><span class="status warning">{{ item.status }}</span></div>
            <div class="review-data"><span>Amount <b>{{ (item.amountMinor/100).toFixed(2) }} {{ item.currency }}</b></span><span>Risk score <b>{{ item.riskScore ?? 'N/A' }}</b></span><span>Decision <b>{{ item.riskDecision }}</b></span></div>
            <small>Source {{ item.sourceAccountId }} · Customer {{ item.customerId }}</small>
            <label>Review rationale<textarea [(ngModel)]="reasons[item.transactionId]" maxlength="500" placeholder="Document evidence and decision rationale"></textarea></label>
            <div class="actions"><button class="secondary" (click)="openCase(item)">View case file</button><button (click)="decide(item,'APPROVE')" [disabled]="busy===item.transactionId">Approve for posting queue</button><button class="danger" (click)="decide(item,'REJECT')" [disabled]="busy===item.transactionId">Reject transfer</button></div>
          </article>

          <article class="case-file" *ngIf="selectedCase">
            <div class="panel-head"><div><p class="eyebrow">INVESTIGATION</p><h2>Risk case file</h2></div><button class="secondary" (click)="selectedCase=null">Close</button></div>
            <p><b>{{ selectedCase.transfer.transactionId }}</b> · {{ selectedCase.transfer.status }}</p>
            <h3>Risk decision history</h3>
            <div class="audit-row" *ngFor="let event of selectedCase.riskHistory">
              <div><b>{{ event.decision }} · Score {{ event.riskScore }}</b><small>{{ event.modelVersion }} / {{ event.policyVersion }}</small><small>{{ event.evaluatedAt | date:'medium' }}</small></div>
              <p>{{ event.reasonCodes }}</p>
            </div>
            <h3>Analyst actions</h3>
            <div class="audit-row" *ngFor="let action of selectedCase.analystActions">
              <div><b>{{ action.decision }} · {{ action.actorSubject }}</b><small>{{ action.createdAt | date:'medium' }}</small></div><p>{{ action.reason }}</p>
            </div>
          </article>
        </section>

        <section *ngIf="section==='analytics'" class="panel">
          <div class="panel-head"><div><p class="eyebrow">FRAUD INTELLIGENCE</p><h2>Risk analytics · last 24 hours</h2></div><button class="secondary" (click)="loadAnalytics()">Refresh</button></div>
          <p class="message" *ngIf="message">{{ message }}</p>
          <div class="metrics" *ngIf="analytics">
            <article><p>Evaluations</p><strong>{{ analytics.decisionsLast24Hours }}</strong><small>Recorded risk decisions</small></article>
            <article><p>Manual reviews</p><strong>{{ analytics.manualReviews }}</strong><small>Require analyst attention</small></article>
            <article><p>Step-up challenges</p><strong>{{ analytics.stepUpChallenges }}</strong><small>Additional verification</small></article>
            <article><p>Average risk score</p><strong>{{ analytics.averageRiskScore }}</strong><small>Out of 100</small></article>
          </div>
          <h3>Risk score distribution</h3>
          <div class="distribution" *ngFor="let bucket of analytics?.scoreDistribution">
            <span>{{ bucket.range }}</span><div class="bar"><i [style.width.%]="analytics?.decisionsLast24Hours ? bucket.count / analytics!.decisionsLast24Hours * 100 : 0"></i></div><b>{{ bucket.count }}</b>
          </div>
          <h3>Decision distribution</h3>
          <div class="queue" *ngFor="let item of analytics?.decisionDistribution"><b>{{ item.decision }}</b><strong>{{ item.count }}</strong></div>
          <p class="empty" *ngIf="analytics?.decisionsLast24Hours===0">No risk evaluations were recorded in the last 24 hours.</p>
        </section>

        <section *ngIf="section==='recovery'" class="panel">
          <div class="panel-head"><div><p class="eyebrow">RESILIENCE</p><h2>Approved transfer recovery</h2></div><button class="secondary" (click)="loadRecovery()">Refresh</button></div>
          <p class="message">Only APPROVED transfers are listed. Recovery replays the original idempotency key against the ledger.</p>
          <p class="message" *ngIf="message">{{ message }}</p>
          <article class="review-card" *ngFor="let item of recoveries">
            <div class="review-top"><div><b>{{ item.reference }}</b><small>{{ item.transactionId }}</small></div><span class="status warning">APPROVED</span></div>
            <div class="review-data"><span>Amount <b>{{ (item.amountMinor/100).toFixed(2) }} {{ item.currency }}</b></span><span>Customer <b>{{ item.customerId }}</b></span></div>
            <button (click)="recover(item)" [disabled]="busy===item.transactionId">Replay safely to ledger</button>
          </article>
          <div *ngIf="!recoveries.length && !loading" class="empty">No approved transfers are waiting for recovery.</div>
        </section>
        <section *ngIf="section==='audit'" class="panel">
          <div class="panel-head"><div><p class="eyebrow">GOVERNANCE</p><h2>Operations audit trail</h2></div><button class="secondary" (click)="loadAudit()">Refresh</button></div>
          <p class="message" *ngIf="message">{{ message }}</p>
          <div class="audit-row" *ngFor="let event of auditEvents">
            <div><b>{{ event.action }} · {{ event.targetType }}</b><small>{{ event.targetId }} · {{ event.actorSubject }}</small><small>{{ event.createdAt | date:'medium' }}</small></div>
            <p>{{ event.reason }}</p>
          </div>
          <div *ngIf="!auditEvents.length && !loading" class="empty">No audit events found.</div>
        </section>
        <p class="disclaimer">Administrative actions require backend role authorization. Account and transfer controls must be used according to documented operational procedures.</p>
      </section>
    </main>`
})
export class DashboardComponent implements OnInit, OnDestroy {
  private readonly auth = inject(KeycloakService);
  private readonly operations = inject(OperationsService);
  private readonly bankingEvents = inject(BankingEventsService);
  private eventSubscription?: Subscription;
  liveStatus = 'LIVE UPDATES CONNECTING';
  section: 'overview' | 'risk' | 'analytics' | 'recovery' | 'audit' = 'overview';
  reviews: ReviewItem[] = [];
  recoveries: ReviewItem[] = [];
  auditEvents: Array<{eventId:string;actorSubject:string;action:string;targetType:string;targetId:string;reason:string;createdAt:string}> = [];
  reasons: Record<string,string> = {};
  analytics: RiskAnalytics | null = null;
  selectedCase: RiskCaseFile | null = null;
  message = '';
  loading = false;
  busy = '';
  get username(): string { return this.auth.username; }
  get roles(): string {
    return ['BANK_OPERATOR','RISK_ANALYST','COMPLIANCE_OFFICER','ADMINISTRATOR'].filter(role => this.auth.hasRole(role)).join(', ') || 'CUSTOMER';
  }
  ngOnInit(): void {
    this.loadRisk();
    this.eventSubscription = this.bankingEvents.events().subscribe({
      next: event => { this.liveStatus = 'LIVE UPDATES CONNECTED'; if (event.eventType === 'RISK_REVIEW_CREATED' || event.eventType === 'TRANSACTION_STATUS_CHANGED') void this.loadRisk(); },
      error: () => { this.liveStatus = 'LIVE UPDATES DISCONNECTED'; }
    });
  }
  ngOnDestroy(): void { this.eventSubscription?.unsubscribe(); }
  async logout(): Promise<void> { await this.auth.logout(); }
  async loadRisk(): Promise<void> {
    this.loading=true; this.message='';
    try { const page=await this.operations.riskQueue(); this.reviews=page.content; }
    catch(error) { this.message=error instanceof Error?error.message:'Unable to load risk queue.'; }
    finally { this.loading=false; }
  }
  async decide(item: ReviewItem, decision: 'APPROVE'|'REJECT'): Promise<void> {
    const reason=(this.reasons[item.transactionId]??'').trim();
    if (!reason) { this.message='A documented rationale is required.'; return; }
    this.busy=item.transactionId; this.message='';
    try {
      await this.operations.decide(item.transactionId,decision,reason);
      this.message=`Transfer ${decision.toLowerCase()} decision recorded.`;
      await this.loadRisk();
    } catch(error) { this.message=error instanceof Error?error.message:'Decision failed.'; }
    finally { this.busy=''; }
  }
  async loadAnalytics(): Promise<void> {
    this.loading=true; this.message='';
    try { this.analytics=await this.operations.riskAnalytics(); }
    catch(error) { this.message=error instanceof Error?error.message:'Unable to load risk analytics.'; }
    finally { this.loading=false; }
  }
  async openCase(item: ReviewItem): Promise<void> {
    this.message='';
    try { this.selectedCase=await this.operations.riskCaseFile(item.transactionId); }
    catch(error) { this.message=error instanceof Error?error.message:'Unable to load risk case file.'; }
  }
  async loadRecovery(): Promise<void> {
    this.loading=true; this.message='';
    try { const page=await this.operations.recoveryQueue(); this.recoveries=page.content; }
    catch(error) { this.message=error instanceof Error?error.message:'Unable to load recovery queue.'; }
    finally { this.loading=false; }
  }
  async recover(item: ReviewItem): Promise<void> {
    this.busy=item.transactionId; this.message='';
    try { await this.operations.recover(item.transactionId); this.message='Transfer replay completed. Verify its final status in transaction history.'; await this.loadRecovery(); }
    catch(error) { this.message=error instanceof Error?error.message:'Recovery attempt failed.'; }
    finally { this.busy=''; }
  }
  async loadAudit(): Promise<void> {
    this.loading=true; this.message='';
    try { const page=await this.operations.auditTrail(); this.auditEvents=page.content; }
    catch(error) { this.message=error instanceof Error?error.message:'Unable to load audit trail.'; }
    finally { this.loading=false; }
  }
}
