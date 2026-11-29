import { Routes } from '@angular/router';
import { DashboardComponent } from './dashboard/dashboard.component';
import { LoginComponent } from './login/login.component';
import { ComplianceComponent } from './compliance/compliance.component';
import { FraudIntelligenceComponent } from './fraud-intelligence/fraud-intelligence.component';
import { TransactionNetworkComponent } from './transaction-network/transaction-network.component';
import { PaymentControlCenterComponent } from './operations/payment-control-center.component';
import { authenticatedGuard, operatorGuard, complianceGuard } from './auth/auth.guard';

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  { path: 'forbidden', component: LoginComponent },
  { path: 'payment-operations', component: PaymentControlCenterComponent, canActivate: [authenticatedGuard, operatorGuard] },
  { path: 'transaction-network', component: TransactionNetworkComponent, canActivate: [authenticatedGuard, operatorGuard] },
  { path: 'fraud-intelligence', component: FraudIntelligenceComponent, canActivate: [authenticatedGuard, operatorGuard] },
  { path: 'compliance', component: ComplianceComponent, canActivate: [authenticatedGuard, complianceGuard] },
  { path: '', component: DashboardComponent, canActivate: [authenticatedGuard, operatorGuard] },
  { path: '**', redirectTo: '' }
];
