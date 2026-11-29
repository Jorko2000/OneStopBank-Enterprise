import { Injectable, inject } from '@angular/core';
import { KeycloakService } from '../auth/keycloak.service';

export interface ReviewItem {
  transactionId: string;
  customerId: string;
  sourceAccountId: string;
  destinationAccountId: string;
  amountMinor: number;
  currency: string;
  reference: string;
  status: string;
  riskDecision: string;
  riskScore: number | null;
  createdAt: string;
  updatedAt: string;
  reviewReason: string | null;
}
export interface Page<T> { content: T[]; totalElements: number; totalPages: number; number: number; }

@Injectable({ providedIn: 'root' })
export class OperationsService {
  private readonly auth = inject(KeycloakService);
  private readonly transactionUrl = 'http://localhost:8084/api/v1/operations';
  private readonly ledgerUrl = 'http://localhost:8083/api/v1/operations';

  private throughGateway(url: string): string {
    const routes: Array<[string, string]> = [
      ['http://localhost:8084/', '/api/v1/proxy/transactions/'],
      ['http://localhost:8083/', '/api/v1/proxy/accounts/'],
      ['http://localhost:8087/', '/api/v1/proxy/compliance/'],
      ['http://localhost:8090/v1/', '/api/v1/proxy/analytics/v1/']
    ];
    const route = routes.find(([origin]) => url.startsWith(origin));
    if (!route) throw new Error('The requested service is not available through the API gateway.');
    return route[1] + url.slice(route[0].length);
  }

  private async request<T>(url: string, init: RequestInit = {}): Promise<T> {
    const token = await this.auth.getAccessToken();
    if (!token) throw new Error('Your session has expired. Sign in again.');
    const headers = new Headers(init.headers);
    headers.set('Authorization', `Bearer ${token}`);
    if (init.body) headers.set('Content-Type', 'application/json');
    const response = await fetch(this.throughGateway(url), { ...init, headers });
    if (!response.ok) {
      const body = await response.text();
      throw new Error(body || `Operations API returned HTTP ${response.status}`);
    }
    return response.json() as Promise<T>;
  }

  paymentOpsQueue(status = 'ALL', search = ''): Promise<Page<PaymentOpsItem>> {
    const params = new URLSearchParams({ page: '0', size: '50' });
    if (status !== 'ALL') params.set('status', status);
    if (search.trim()) params.set('search', search.trim());
    return this.request(`${this.transactionUrl}/payment-operations?${params.toString()}`);
  }
  paymentOpsSummary(): Promise<PaymentOpsSummary> {
    return this.request(`${this.transactionUrl}/payment-operations/summary`);
  }
  paymentOpsDetail(id: string): Promise<PaymentOpsItem> {
    return this.request(`${this.transactionUrl}/payment-operations/${encodeURIComponent(id)}`);
  }
  requestPaymentReplay(id: string, reason: string, expectedVersion: number): Promise<unknown> {
    return this.request(`${this.transactionUrl}/payment-operations/${encodeURIComponent(id)}/replay`, {
      method: 'POST', body: JSON.stringify({ reason, expectedVersion })
    });
  }

  riskAnalytics(): Promise<RiskAnalytics> {
    return this.request(`${this.transactionUrl}/risk-analytics`);
  }
  riskCaseFile(id: string): Promise<RiskCaseFile> {
    return this.request(`${this.transactionUrl}/risk-reviews/${encodeURIComponent(id)}/case-file`);
  }
  riskQueue(): Promise<Page<ReviewItem>> {
    return this.request(`${this.transactionUrl}/risk-reviews?page=0&size=30`);
  }
  recoveryQueue(): Promise<Page<ReviewItem>> {
    return this.request(`${this.transactionUrl}/recovery-queue?page=0&size=30`);
  }
  recover(id: string): Promise<unknown> {
    return this.request(`${this.transactionUrl}/approved-transfers/${encodeURIComponent(id)}/recover`, { method: 'POST' });
  }
  decide(id: string, decision: 'APPROVE' | 'REJECT', reason: string): Promise<ReviewItem> {
    return this.request(`${this.transactionUrl}/risk-reviews/${encodeURIComponent(id)}/decision`, {
      method: 'POST', body: JSON.stringify({ decision, reason })
    });
  }
  freezeAccount(id: string, reason: string): Promise<{accountId:string;status:string}> {
    return this.request(`${this.ledgerUrl}/accounts/${encodeURIComponent(id)}/freeze`, {
      method: 'POST', body: JSON.stringify({ reason })
    });
  }
  transactionGraph(): Promise<TransactionGraph> {
    return this.request('http://localhost:8090/v1/analytics/graph');
  }
  fraudRiskAnalytics(): Promise<FraudRiskAnalytics> {
    return this.request('http://localhost:8090/v1/analytics/risk');
  }
  createGraphInvestigation(finding: TransactionGraph['riskFindings'][number]): Promise<FraudCase> {
    return this.request('http://localhost:8087/api/v1/compliance/graph-findings', {
      method:'POST', body:JSON.stringify(finding)
    });
  }
  fraudCases(): Promise<FraudCase[]> {
    return this.request('http://localhost:8087/api/v1/compliance/cases');
  }
  assignFraudCase(id:string,investigatorSubject:string): Promise<FraudCase> {
    return this.request(`http://localhost:8087/api/v1/compliance/cases/${encodeURIComponent(id)}/assign`,{method:'POST',body:JSON.stringify({investigatorSubject})});
  }
  updateFraudCase(id:string,status:string,rationale:string): Promise<FraudCase> {
    return this.request(`http://localhost:8087/api/v1/compliance/cases/${encodeURIComponent(id)}/status`,{method:'POST',body:JSON.stringify({status,rationale})});
  }
  addFraudCaseNote(id:string,noteType:string,content:string): Promise<FraudCase> {
    return this.request(`http://localhost:8087/api/v1/compliance/cases/${encodeURIComponent(id)}/notes`,{method:'POST',body:JSON.stringify({noteType,content})});
  }
  complianceAlerts(): Promise<ComplianceAlert[]> {
    return this.request('http://localhost:8087/api/v1/compliance/alerts');
  }
  reviewComplianceAlert(id:string,status:string,rationale:string): Promise<ComplianceAlert> {
    return this.request(`http://localhost:8087/api/v1/compliance/alerts/${encodeURIComponent(id)}/review`, {
      method:'POST', body:JSON.stringify({status,rationale})
    });
  }
  kycProfiles(): Promise<KycProfile[]> {
    return this.request('http://localhost:8087/api/v1/compliance/kyc');
  }
  sarQueue(): Promise<SarDraft[]> {
    return this.request('http://localhost:8087/api/v1/compliance/sar');
  }
  createSar(alertId:string,narrative:string): Promise<SarDraft> {
    return this.request('http://localhost:8087/api/v1/compliance/sar', {
      method:'POST',body:JSON.stringify({alertId,narrative})
    });
  }
  reviewSar(id:string,status:string,narrative:string): Promise<SarDraft> {
    return this.request(`http://localhost:8087/api/v1/compliance/sar/${encodeURIComponent(id)}/review`, {
      method:'POST',body:JSON.stringify({status,narrative})
    });
  }
  auditTrail(): Promise<Page<{eventId:string;actorSubject:string;action:string;targetType:string;targetId:string;reason:string;createdAt:string}>> {
    return this.request(`${this.ledgerUrl}/audit?page=0&size=30`);
  }
}

export interface RiskAnalytics {
  decisionsLast24Hours: number;
  manualReviews: number;
  stepUpChallenges: number;
  rejected: number;
  averageRiskScore: number;
  scoreDistribution: Array<{range:string;count:number}>;
  decisionDistribution: Array<{decision:string;count:number}>;
}
export interface RiskCaseFile {
  transfer: ReviewItem;
  riskHistory: Array<{decision:string;riskScore:number;reasonCodes:string;modelVersion:string;policyVersion:string;evaluatedAt:string}>;
  analystActions: Array<{actorSubject:string;decision:string;reason:string;createdAt:string}>;
}

export interface ComplianceAlert {
  id:string; sourceEventId:string; customerId:string; transactionId:string;
  amountMinor:number; currency:string; ruleCodes:string; severity:string; status:string;
  rationale:string|null; createdAt:string; reviewedBy:string|null; reviewedAt:string|null;
}
export interface KycProfile {
  customerId:string; legalName:string; countryCode:string; status:string; riskRating:string;
  evidenceReference:string|null; reviewedBy:string|null; updatedAt:string;
}

export interface SarDraft {
  id:string; alertId:string; status:string; narrative:string; createdBy:string;
  updatedBy:string; createdAt:string; updatedAt:string; submittedAt:string|null;
}

export interface FraudCase {
  id:string; alertId:string; status:string; priority:string; assignedTo:string|null;
  createdAt:string; updatedAt:string;
  notes:Array<{id:string;author:string;noteType:string;content:string;createdAt:string}>;
}

export interface FraudRiskAnalytics {
  generatedAt:string; events:number; decisions:Record<string,number>;
  scoreBuckets:Array<{label:string;count:number}>;
  averageRiskScore:number; highRiskEvents:number;
  recent:Array<{decision:string;riskScore:number;occurredAt:string}>;
}

export interface TransactionGraph {
  generatedAt:string; transactions:number; uniqueAccounts:number; uniqueCustomers:number;
  edges:Array<{sourceAccount_id:string;destinationAccount_id:string;transfers:number;totalAmountMinor:number;currency:string}>;
  repeatedCounterparties:Array<{sourceAccount_id:string;destinationAccount_id:string;transfers:number;totalAmountMinor:number;currency:string}>;
  circularPatterns:Array<{accounts:string[];currency:string;totalAmountMinor:number}>;
  riskFindings:Array<{findingId:string;pattern:string;riskScore:number;severity:string;accounts:string[];currency:string;observedTransfers:number;totalAmountMinor:number;reasons:string[]}>;
}

export interface PaymentOpsSummary { total:number; inProgress:number; failed:number; overdue:number; generatedAt?:string; }
export interface PaymentOpsEvent { eventType:string; occurredAt:string; actor:string; description:string; }
export interface PaymentOpsItem {
  paymentId:string; reference:string; amountMinor:number; currency:string; status:string;
  createdAt:string; version:number; events:PaymentOpsEvent[];
}
