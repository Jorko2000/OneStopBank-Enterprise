import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { OperationsService, TransactionGraph } from '../operations/operations.service';

@Component({
 standalone:true, selector:'osb-transaction-network', imports:[CommonModule],
 template:`<main class="shell">
  <header><div><p class="eyebrow">ONESTOPBANK / NETWORK INTELLIGENCE</p><h1>Transaction Network Intelligence</h1><p>Account-to-account transfer relationships and circular movement signals</p></div><button (click)="load()">Refresh</button></header>
  <p class="message" *ngIf="message">{{message}}</p>
  <section class="kpis" *ngIf="data">
   <article><small>Posted transfers</small><strong>{{data.transactions}}</strong></article>
   <article><small>Unique accounts</small><strong>{{data.uniqueAccounts}}</strong></article>
   <article><small>Unique customers</small><strong>{{data.uniqueCustomers}}</strong></article>
  </section>
  <section class="panel" *ngIf="data"><h2>Account relationship network</h2>
   <p class="muted">Each directed connection represents one or more posted transfers. Amounts are shown in minor currency units. The view is limited to events available to the local graph journal.</p>
   <svg viewBox="0 0 720 330" role="img" aria-label="Account relationship graph">
    <g *ngFor="let e of data.edges;let i=index">
     <line [attr.x1]="nodeX(e.sourceAccount_id)" [attr.y1]="nodeY(e.sourceAccount_id)" [attr.x2]="nodeX(e.destinationAccount_id)" [attr.y2]="nodeY(e.destinationAccount_id)" stroke="#7392a8" stroke-width="2" opacity=".7"/>
    </g>
    <g *ngFor="let n of nodes;let i=index">
     <circle [attr.cx]="nodeX(n)" [attr.cy]="nodeY(n)" r="18" fill="#d9eaf3" stroke="#376987" stroke-width="2"/>
     <text [attr.x]="nodeX(n)" [attr.y]="nodeY(n)+4" text-anchor="middle" font-size="9" fill="#203449">{{i+1}}</text>
    </g>
   </svg>
   <div class="legend"><span *ngFor="let n of nodes;let i=index">{{i+1}} · {{n}}</span></div>
  </section>
  <section class="panel" *ngIf="data"><h2>Explainable graph risk findings</h2>
   <article class="finding" *ngFor="let f of data.riskFindings">
    <div><b>{{f.pattern}}</b><strong>{{f.riskScore}} / 100 · {{f.severity}}</strong></div>
    <p>{{f.accounts.join(' → ')}}</p><small>{{f.observedTransfers}} observed transfers · {{f.totalAmountMinor}} {{f.currency}} minor units</small>
    <ul><li *ngFor="let reason of f.reasons">{{reason}}</li></ul>
    <button [disabled]="submitting===f.findingId" (click)="openInvestigation(f)">Create / open investigation case</button>
   </article>
   <p class="muted" *ngIf="!data.riskFindings.length">No graph risk findings in the current event history.</p>
   <p class="warning">Scores are deterministic investigation-priority heuristics, not calibrated fraud probabilities or automatic accusations.</p>
  </section>
  <section class="panel" *ngIf="data"><h2>Repeated account relationships</h2>
   <div class="row" *ngFor="let e of data.repeatedCounterparties"><span>{{short(e.sourceAccount_id)}} → {{short(e.destinationAccount_id)}}</span><b>{{e.transfers}} transfers</b><small>{{e.totalAmountMinor}} {{e.currency}} minor units</small></div>
   <p class="muted" *ngIf="!data.repeatedCounterparties.length">No repeated directed relationships observed.</p>
  </section>
  <section class="panel" *ngIf="data"><h2>Three-account circular movement candidates</h2>
   <article class="cycle" *ngFor="let c of data.circularPatterns"><b>{{c.accounts.length}} account cycle</b><p>{{c.accounts.join(' → ')}} → first account</p><small>{{c.totalAmountMinor}} minor units · {{c.currency || 'currency mixed or unavailable'}}</small></article>
   <p class="muted" *ngIf="!data.circularPatterns.length">No three-account directed cycles detected in the observed events.</p>
   <p class="warning">A cycle is a pattern for analyst review, not proof of money laundering or fraud.</p>
  </section>
 </main>`,
 styles:[`.shell{max-width:1150px;margin:38px auto;padding:24px;font-family:Inter,Arial;color:#203449}.shell header{display:flex;justify-content:space-between;align-items:center;gap:16px}.eyebrow{font-size:11px;letter-spacing:1.5px;color:#688096}.shell h1{font-size:30px;margin:6px 0}.shell button{padding:10px 16px;border:1px solid #d5dfe8;border-radius:8px;background:white;cursor:pointer}.kpis{display:grid;grid-template-columns:repeat(3,1fr);gap:14px;margin:26px 0}.kpis article,.panel{border:1px solid #e0e7ed;border-radius:12px;padding:18px;margin:14px 0}.kpis small{display:block;color:#718397}.kpis strong{display:block;font-size:30px;margin-top:10px}.panel svg{width:100%;max-height:330px;background:#f8fafb;border-radius:10px}.legend{display:grid;grid-template-columns:repeat(2,1fr);gap:6px;font-size:11px;color:#60768a}.legend span{overflow-wrap:anywhere}.finding{border:1px solid #e4eaf0;border-radius:9px;padding:14px;margin:10px 0}.finding>div{display:flex;justify-content:space-between;gap:12px;flex-wrap:wrap}.finding strong{color:#9a6228}.finding p{overflow-wrap:anywhere}.finding ul{font-size:12px;color:#687e91}.row,.cycle{display:flex;justify-content:space-between;gap:12px;padding:12px 0;border-bottom:1px solid #edf1f5;flex-wrap:wrap}.cycle{display:block}.muted,.message,.warning{font-size:12px;color:#718397}.warning{color:#9a6228}.message{color:#9a6228}@media(max-width:650px){.shell header{align-items:flex-start;flex-direction:column}.kpis{grid-template-columns:1fr}}`]
})
export class TransactionNetworkComponent implements OnInit {
 private readonly api=inject(OperationsService); data:TransactionGraph|null=null;message='';submitting='';
 async openInvestigation(f:TransactionGraph['riskFindings'][number]){
  this.submitting=f.findingId;
  try { const c=await this.api.createGraphInvestigation(f); this.message=`Investigation case ${c.id} is available in the Fraud Cases workspace.`; }
  catch(e){this.message=e instanceof Error?e.message:'Unable to create investigation case.';}
  finally {this.submitting='';}
 }
 get nodes():string[]{const values=new Set<string>();for(const e of this.data?.edges||[]){values.add(e.sourceAccount_id);values.add(e.destinationAccount_id);}return [...values].slice(0,24);}
 ngOnInit(){this.load();}
 async load(){try{this.data=await this.api.transactionGraph();this.message='';}catch(e){this.message=e instanceof Error?e.message:'Transaction graph service is unavailable.';}}
 nodeX(id:string){const i=this.nodes.indexOf(id),n=Math.max(1,this.nodes.length);return 360+Math.cos(2*Math.PI*i/n)*260;}
 nodeY(id:string){const i=this.nodes.indexOf(id),n=Math.max(1,this.nodes.length);return 165+Math.sin(2*Math.PI*i/n)*115;}
 short(id:string){return id.length>18?id.slice(0,8)+'…'+id.slice(-5):id;}
}
