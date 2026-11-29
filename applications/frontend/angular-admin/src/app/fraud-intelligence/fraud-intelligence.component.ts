import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { OperationsService, FraudRiskAnalytics } from '../operations/operations.service';

@Component({
 standalone:true, selector:'osb-fraud-intelligence', imports:[CommonModule],
 template:`<main class="shell">
  <header><div><p class="eyebrow">ONESTOPBANK / FINANCIAL INTELLIGENCE</p><h1>Real-time Fraud Intelligence</h1><p>Kafka-fed risk decision analytics and operational signals</p></div><button (click)="load()">Refresh</button></header>
  <p class="message" *ngIf="message">{{message}}</p>
  <section class="kpis" *ngIf="data">
   <article><small>Events processed</small><strong>{{data.events}}</strong></article>
   <article><small>High-risk events (score ≥ 70)</small><strong>{{data.highRiskEvents}}</strong></article>
   <article><small>Average risk score</small><strong>{{data.averageRiskScore | number:'1.1-1'}}</strong></article>
  </section>
  <section class="panel" *ngIf="data"><h2>Risk score distribution</h2>
   <div class="bar" *ngFor="let b of data.scoreBuckets"><label>{{b.label}}</label><div class="track"><span [style.width.%]="width(b.count)"></span></div><b>{{b.count}}</b></div>
  </section>
  <section class="panel" *ngIf="data"><h2>Decision distribution</h2>
   <div class="decision" *ngFor="let d of decisionEntries()"><span>{{d[0]}}</span><strong>{{d[1]}}</strong></div>
  </section>
  <section class="panel" *ngIf="data"><h2>Recent risk activity</h2>
   <div class="activity" *ngFor="let e of data.recent"><b>{{e.decision}}</b><span>Risk score {{e.riskScore}}</span><small>{{e.occurredAt | date:'medium'}}</small></div>
   <p class="muted">Recent entries contain decision metadata only; transaction identifiers and customer information are not exposed by this analytics endpoint.</p>
   <small>Snapshot generated {{data.generatedAt | date:'medium'}}</small>
  </section>
 </main>`,
 styles:[`.shell{max-width:1150px;margin:38px auto;padding:24px;font-family:Inter,Arial;color:#203449}.shell header{display:flex;justify-content:space-between;align-items:center;gap:16px}.eyebrow{font-size:11px;letter-spacing:1.5px;color:#688096}.shell h1{font-size:30px;margin:6px 0}.shell button{padding:10px 16px;border:1px solid #d5dfe8;border-radius:8px;background:white;cursor:pointer}.kpis{display:grid;grid-template-columns:repeat(3,1fr);gap:14px;margin:26px 0}.kpis article,.panel{border:1px solid #e0e7ed;border-radius:12px;padding:18px;margin:14px 0}.kpis small,.panel small{display:block;color:#718397}.kpis strong{display:block;font-size:30px;margin-top:10px}.bar{display:grid;grid-template-columns:75px 1fr 40px;gap:12px;align-items:center;margin:16px 0}.track{height:12px;background:#edf1f5;border-radius:20px;overflow:hidden}.track span{display:block;height:100%;background:#3c789d;border-radius:20px}.decision,.activity{display:flex;justify-content:space-between;gap:16px;padding:12px 0;border-bottom:1px solid #edf1f5}.activity small{min-width:150px;text-align:right}.muted,.message{color:#718397;font-size:12px;margin-top:16px}@media(max-width:650px){.shell header{align-items:flex-start;flex-direction:column}.kpis{grid-template-columns:1fr}.activity{flex-wrap:wrap}.activity small{text-align:left}}`]
})
export class FraudIntelligenceComponent implements OnInit {
 private readonly api=inject(OperationsService); data:FraudRiskAnalytics|null=null; message='';
 ngOnInit(){this.load();}
 async load(){try{this.data=await this.api.fraudRiskAnalytics();this.message='';}catch(e){this.message=e instanceof Error?e.message:'Analytics service is unavailable.';}}
 width(count:number){const max=Math.max(1,...(this.data?.scoreBuckets.map(x=>x.count)||[]));return count/max*100;}
 decisionEntries(){return Object.entries(this.data?.decisions||{}).sort((a,b)=>b[1]-a[1]);}
}
