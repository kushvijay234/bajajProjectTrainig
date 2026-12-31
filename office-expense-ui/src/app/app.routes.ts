import { Routes } from '@angular/router';
import { authGuard } from './security/auth.guard';
import { LoginComponent } from './pages/auth/login.component';
import { FinanceDashboardComponent } from './pages/finance/finance-dashboard.component';
import { FinanceBillsComponent } from './pages/finance/finance-bills.component';
import { FinanceBudgetsComponent } from './pages/finance/finance-budgets.component';
import { FinanceSyncComponent } from './pages/finance/finance-sync.component';
import { FinanceReportsComponent } from './pages/finance/finance-reports.component';
import { EmployeeClaimsComponent } from './pages/employee/employee-claims.component';
import { EmployeeReportsComponent } from './pages/employee/employee-reports.component';
import { HrExpensesComponent } from './pages/hr/hr-expenses.component';
import { HrReportsComponent } from './pages/hr/hr-reports.component';
import { AdminExpensesComponent } from './pages/admin/admin-expenses.component';
import { AdminBudgetsComponent } from './pages/admin/admin-budgets.component';
import { AdminLedgerComponent } from './pages/admin/admin-ledger.component';
import { AdminReportsComponent } from './pages/admin/admin-reports.component';

export const routes: Routes = [
  { path: '', redirectTo: 'login', pathMatch: 'full' },
  { path: 'login', component: LoginComponent },

  { path: 'finance/dashboard', component: FinanceDashboardComponent, canActivate: [authGuard], data: { roles: ['FINANCE_HEAD'] } },
  { path: 'finance/bills', component: FinanceBillsComponent, canActivate: [authGuard], data: { roles: ['FINANCE_HEAD'] } },
  { path: 'finance/budgets', component: FinanceBudgetsComponent, canActivate: [authGuard], data: { roles: ['FINANCE_HEAD'] } },
  { path: 'finance/sync', component: FinanceSyncComponent, canActivate: [authGuard], data: { roles: ['FINANCE_HEAD'] } },
  { path: 'finance/reports', component: FinanceReportsComponent, canActivate: [authGuard], data: { roles: ['FINANCE_HEAD'] } },

  { path: 'employee/claims', component: EmployeeClaimsComponent, canActivate: [authGuard], data: { roles: ['EMPLOYEE', 'HR', 'ADMIN', 'FINANCE_HEAD'] } },
  { path: 'employee/reports', component: EmployeeReportsComponent, canActivate: [authGuard], data: { roles: ['EMPLOYEE', 'HR', 'ADMIN', 'FINANCE_HEAD'] } },

  { path: 'hr/expenses', component: HrExpensesComponent, canActivate: [authGuard], data: { roles: ['HR', 'FINANCE_HEAD'] } },
  { path: 'hr/reports', component: HrReportsComponent, canActivate: [authGuard], data: { roles: ['HR', 'FINANCE_HEAD'] } },

  { path: 'admin/expenses', component: AdminExpensesComponent, canActivate: [authGuard], data: { roles: ['ADMIN', 'FINANCE_HEAD'] } },
  { path: 'admin/budgets', component: AdminBudgetsComponent, canActivate: [authGuard], data: { roles: ['ADMIN', 'FINANCE_HEAD'] } },
  { path: 'admin/ledger', component: AdminLedgerComponent, canActivate: [authGuard], data: { roles: ['ADMIN', 'FINANCE_HEAD'] } },
  { path: 'admin/reports', component: AdminReportsComponent, canActivate: [authGuard], data: { roles: ['ADMIN', 'FINANCE_HEAD'] } },

  { path: '**', redirectTo: 'login' }
];
