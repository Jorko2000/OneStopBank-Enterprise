import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { OperationsService, ComplianceAlert, KycProfile, SarDraft, FraudCase } from '../operations/operations.service';

@Component({
 standalone:true, selector:'osb-compliance', imports:[CommonModule,FormsModule],
 template: `
 <main class="compliance-shell">
  <header><div><p class="eyebrow">ONESTOPBANK / GOVERNANCE</p><h1>AML & KYC Operations</h1><p>Customer due diligence and transaction monitoring work queues</p></div><a href="/">Back to operations</a></header>
  <div class="tabs"><button [class.active]="tab==='alerts'" (click)="tab='alerts'">AML alerts ({{alerts.length}})</button><button [class.active]="tab==='kyc'" (click)="tab='kyc'">KYC profiles ({{profiles.length}})</button><button [class.active]="tab==='sar'" (click)="tab='sar'">SAR drafts ({{reports.length}})</button><button [class.active]="tab==='cases'" (click)="tab='cases'">Investigation cases ({{cases.length}})</button></div>
  <p class="message" *ngIf="message">{{message}}</p>
  <section *ngIf="tab==='alerts'">
   <div class="toolbar"><h2>Open monitoring alerts</h2><button (click)="load()">Refresh</button></div>
   <article class="alert" *ngFor="let a of alerts">
    <div class="alert-head"><div><b>{{a.severity}} · {{a.ruleCodes}}</b><small>{{a.id}} · {{a.createdAt | date:'medium'}}</small></div><span>{{a.status}}</span></div>
    <p>Customer {{a.customerId}} · Transaction {{a.transactionId}}</p>
    <strong>{{(a.amountMinor/100).toFixed(2)}} {{a.currency}}</strong>
    <label>Investigation rationale<textarea [(ngModel)]="reasons[a.id]" maxlength="1000" placeholder="Record evidence and investigation outcome"></textarea></label>
    <div class="actions">
     <button (click)="review(a,'UNDER_REVIEW')">Assign / review</button>
     <button (click)="review(a,'ESCALATED')">Escalate</button>
     <button (click)="review(a,'CLOSED_FALSE_POSITIVE')">Close false positive</button>
     <button (click)="createSar(a)">Create SAR draft</button>
     <button (click)="review(a,'CLOSED_REPORTED')">Close / reported</button>
    </div>
   </article>
   <p class="empty" *ngIf="!alerts.length">No open AML alerts.</p>
  </section>
  <section *ngIf="tab==='cases'">
   <div class="toolbar"><h2>Fraud investigation work queue</h2><button (click)="load()">Refresh</button></div>
   <article class="alert" *ngFor="let c of cases">
    <div class="alert-head"><div><b>{{c.priority}} · {{c.status}}</b><small>Case {{c.id}} · Alert {{c.alertId}}</small></div><span>{{c.assignedTo || 'Unassigned'}}</span></div>
    <label>Investigator subject<input [(ngModel)]="assignees[c.id]" placeholder="Keycloak user subject"></label>
    <div class="actions"><button (click)="assign(c)">Assign investigator</button><button (click)="caseStatus(c,'ESCALATED')">Escalate</button><button (click)="caseStatus(c,'CLOSED')">Close case</button></div>
    <label>Investigation note<textarea [(ngModel)]="caseNotes[c.id]" maxlength="5000" placeholder="Record findings, evidence references or decisions"></textarea></label>
    <div class="actions"><button (click)="addNote(c,'INVESTIGATION')">Add investigation note</button><button (click)="addNote(c,'EVIDENCE_REFERENCE')">Add evidence reference</button></div>
    <div class="kyc" *ngFor="let n of c.notes"><div><b>{{n.noteType}} · {{n.author}}</b><small>{{n.createdAt | date:'medium'}}</small></div><p>{{n.content}}</p></div>
   </article>
   <p class="empty" *ngIf="!cases.length">No fraud investigation cases found.</p>
  </section>
  <section *ngIf="tab==='kyc'">
   <div class="toolbar"><h2>Customer due diligence</h2><button (click)="load()">Refresh</button></div>
   <article class="kyc" *ngFor="let p of profiles">
    <div><b>{{p.legalName}}</b><small>{{p.customerId}} · {{p.countryCode}}</small></div>
    <span>{{p.status}} · {{p.riskRating}} risk</span>
    <small>Evidence reference: {{p.evidenceReference || 'Not supplied'}}</small>
   </article>
   <p class="empty" *ngIf="!profiles.length">No KYC profiles found.</p>
  </section>
  <section *ngIf="tab==='sar'">
   <div class="toolbar"><h2>Suspicious activity report workflow</h2><button (click)="load()">Refresh</button></div>
   <article class="alert" *ngFor="let r of reports">
    <div class="alert-head"><b>{{r.status}} · {{r.id}}</b><small>Alert {{r.alertId}}</small></div>
    <p>{{r.narrative}}</p>
    <div class="actions">
     <button *ngIf="r.status==='DRAFT'" (click)="transitionSar(r,'IN_REVIEW')">Send to review</button>
     <button *ngIf="r.status==='IN_REVIEW'" (click)="transitionSar(r,'APPROVED')">Approve</button>
     <button *ngIf="r.status==='DRAFT' || r.status==='IN_REVIEW' || r.status==='APPROVED'" (click)="transitionSar(r,'REJECTED')">Reject</button>
     <button *ngIf="r.status==='APPROVED'" (click)="transitionSar(r,'SUBMITTED')">Mark submitted</button>
    </div>
   </article>
   <p class="empty" *ngIf="!reports.length">No SAR drafts created.</p>
   <p class="message">“Mark submitted” records an internal workflow status only; no regulator filing is performed.</p>
  </section>
 </main>`,
 styles:[`.compliance-shell{max-width:1100px;margin:40px auto;padding:24px;font-family:Inter,Arial;color:#203449}.compliance-shell header,.toolbar,.alert-head{display:flex;justify-content:space-between;align-items:center;gap:16px}.eyebrow{font-size:11px;letter-spacing:1.5px;color:#688096}.compliance-shell h1{font-size:30px;margin:6px 0}.tabs{display:flex;gap:10px;margin:28px 0}.tabs button,.toolbar button,.actions button{border:1px solid #d5dfe8;border-radius:8px;padding:10px 14px;background:#fff;cursor:pointer}.tabs .active{background:#203f5a;color:white}.alert,.kyc{border:1px solid #e0e7ed;border-radius:12px;padding:18px;margin:12px 0}.alert-head small,.kyc small{display:block;color:#718397;margin-top:6px}.alert p{font-size:13px;color:#52687b}.alert label{display:block;margin-top:16px;font-size:12px}.alert textarea,.alert input{display:block;width:100%;min-height:42px;margin-top:6px;padding:10px;border:1px solid #d6e0e8;border-radius:8px}.actions{display:flex;flex-wrap:wrap;gap:8px;margin-top:12px}.actions button{font-size:12px}.kyc{display:grid;grid-template-columns:1fr auto;gap:8px}.message{color:#9a6228}.empty{padding:30px;color:#718397}@media(max-width:650px){.compliance-shell header,.toolbar{align-items:flex-start;flex-direction:column}.kyc{grid-template-columns:1fr}}`]
})
export class ComplianceComponent implements OnInit {
 private readonly api=inject(OperationsService);
 tab:'alerts'|'kyc'|'sar'|'cases'='alerts'; alerts:ComplianceAlert[]=[]; profiles:KycProfile[]=[]; reports:SarDraft[]=[]; cases:FraudCase[]=[]; assignees:Record<string,string>={}; caseNotes:Record<string,string>={};
 reasons:Record<string,string>={}; message='';
 ngOnInit(){this.load();}
 async load(){
  this.message='';
  try { [this.alerts,this.profiles,this.reports,this.cases]=await Promise.all([this.api.complianceAlerts(),this.api.kycProfiles(),this.api.sarQueue(),this.api.fraudCases()]); }
  catch(e){this.message=e instanceof Error?e.message:'Unable to load compliance data.';}
 }
 async assign(c:FraudCase){
  const subject=(this.assignees[c.id]||'').trim(); if(!subject){this.message='Enter the investigator Keycloak subject.';return;}
  try{await this.api.assignFraudCase(c.id,subject);this.message='Investigator assigned.';await this.load();}
  catch(e){this.message=e instanceof Error?e.message:'Unable to assign case.';}
 }
 async caseStatus(c:FraudCase,status:string){
  const rationale=prompt('Enter a rationale for this case action:')?.trim()||'';if(!rationale){this.message='A rationale is required.';return;}
  try{await this.api.updateFraudCase(c.id,status,rationale);this.message='Case status updated.';await this.load();}
  catch(e){this.message=e instanceof Error?e.message:'Unable to update case.';}
 }
 async addNote(c:FraudCase,type:string){
  const content=(this.caseNotes[c.id]||'').trim();if(!content){this.message='Enter investigation content first.';return;}
  try{await this.api.addFraudCaseNote(c.id,type,content);this.caseNotes[c.id]='';this.message='Case note added.';await this.load();}
  catch(e){this.message=e instanceof Error?e.message:'Unable to add case note.';}
 }
 async createSar(a:ComplianceAlert){
  const narrative=(this.reasons[a.id]||'').trim();
  if(!narrative){this.message='Add investigation details before creating a SAR draft.';return;}
  try{await this.api.createSar(a.id,narrative);this.tab='sar';this.message='SAR draft created for internal review.';await this.load();}
  catch(e){this.message=e instanceof Error?e.message:'Unable to create SAR draft.';}
 }
 async transitionSar(r:SarDraft,status:string){
  try{await this.api.reviewSar(r.id,status,r.narrative);this.message='SAR workflow updated.';await this.load();}
  catch(e){this.message=e instanceof Error?e.message:'Unable to update SAR workflow.';}
 }
 async review(a:ComplianceAlert,status:string){
  const rationale=(this.reasons[a.id]||'').trim();
  if(!rationale){this.message='A written investigation rationale is required.';return;}
  try{await this.api.reviewComplianceAlert(a.id,status,rationale);this.message='Compliance action recorded.';await this.load();}
  catch(e){this.message=e instanceof Error?e.message:'Unable to update alert.';}
 }
}
