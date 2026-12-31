import { Injectable, inject, signal } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  AdminBudget,
  AdminExpense,
  AuditLog,
  CategoryInfo,
  EmployeeClaim,
  FinanceBill,
  FinanceBudget,
  HrExpense,
  LedgerEntry,
  PaymentInfo
} from '../models/models';

export interface Notice {
  type: 'success' | 'error';
  message: string;
}

@Injectable({ providedIn: 'root' })
export class NotificationService {
  readonly notice = signal<Notice | null>(null);

  showSuccess(message: string): void {
    this.notice.set({ type: 'success', message });
  }

  showError(message: string): void {
    this.notice.set({ type: 'error', message });
  }

  clear(): void {
    this.notice.set(null);
  }
}

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  private toParams(obj: Record<string, string | number | undefined | null>): HttpParams {
    let params = new HttpParams();
    for (const [k, v] of Object.entries(obj)) {
      if (v !== undefined && v !== null && String(v).trim() !== '') {
        params = params.set(k, String(v));
      }
    }
    return params;
  }

  // ==================== EMPLOYEE SERVICE (8081) ====================
  getEmployeeCategories(): Observable<CategoryInfo[]> {
    return this.http.get<CategoryInfo[]>('/api/v1/employee/claims/categories');
  }

  getEmployeeClaims(filters: { employeeId?: string; status?: string; category?: string; year?: string | number; month?: string | number } = {}): Observable<EmployeeClaim[]> {
    return this.http.get<EmployeeClaim[]>('/api/v1/employee/claims', { params: this.toParams(filters) });
  }

  submitEmployeeClaim(body: EmployeeClaim): Observable<EmployeeClaim> {
    return this.http.post<EmployeeClaim>('/api/v1/employee/claims', body);
  }

  approveEmployeeClaimByHr(id: number, body: { approvedBy?: string; approved: boolean; remarks?: string }): Observable<EmployeeClaim> {
    return this.http.post<EmployeeClaim>(`/api/v1/employee/claims/${id}/approve-hr`, body);
  }

  approveEmployeeClaimByAdmin(id: number, body: { approvedBy?: string; approved: boolean; remarks?: string }): Observable<EmployeeClaim> {
    return this.http.post<EmployeeClaim>(`/api/v1/employee/claims/${id}/approve-admin`, body);
  }

  verifyEmployeeClaimByManager(id: number, body: { verifiedBy: string; verified: boolean; remarks?: string }): Observable<EmployeeClaim> {
    return this.http.post<EmployeeClaim>(`/api/v1/employee/claims/${id}/verify-manager`, body);
  }

  verifyEmployeeClaimByFinance(id: number, body: { verifiedBy: string; verified: boolean; remarks?: string }): Observable<EmployeeClaim> {
    return this.http.post<EmployeeClaim>(`/api/v1/employee/claims/${id}/verify-finance`, body);
  }

  approveEmployeeClaim(id: number, body: { approvedBy: string; approved: boolean; remarks?: string }): Observable<EmployeeClaim> {
    return this.http.post<EmployeeClaim>(`/api/v1/employee/claims/${id}/approve`, body);
  }

  payEmployeeClaim(id: number, body: PaymentInfo): Observable<EmployeeClaim> {
    return this.http.post<EmployeeClaim>(`/api/v1/employee/claims/${id}/pay`, body);
  }

  deleteEmployeeClaim(id: number): Observable<string> {
    return this.http.delete(`/api/v1/employee/claims/${id}`, { responseType: 'text' });
  }

  getEmployeeMonthlyReport(year: number, month: number): Observable<any> {
    return this.http.get<any>('/api/v1/employee/reports/monthly', { params: this.toParams({ year, month }) });
  }

  getEmployeeYearlyReport(year: number): Observable<any> {
    return this.http.get<any>('/api/v1/employee/reports/yearly', { params: this.toParams({ year }) });
  }

  getEmployeeCategorySummary(year: number): Observable<any[]> {
    return this.http.get<any[]>('/api/v1/employee/reports/category-summary', { params: this.toParams({ year }) });
  }

  getEmployeeIndividualReport(employeeId: string, year: number): Observable<any> {
    return this.http.get<any>(`/api/v1/employee/reports/employee/${encodeURIComponent(employeeId)}`, { params: this.toParams({ year }) });
  }

  // ==================== HR SERVICE (8082) ====================
  getHrCategories(): Observable<CategoryInfo[]> {
    return this.http.get<CategoryInfo[]>('/api/v1/hr/expenses/categories');
  }

  getHrExpenses(filters: { status?: string; category?: string; year?: string | number; month?: string | number } = {}): Observable<HrExpense[]> {
    return this.http.get<HrExpense[]>('/api/v1/hr/expenses', { params: this.toParams(filters) });
  }

  createHrExpense(body: HrExpense): Observable<HrExpense> {
    return this.http.post<HrExpense>('/api/v1/hr/expenses', body);
  }

  approveHrExpense(id: number, body: { approvedBy: string; approved: boolean; remarks?: string }): Observable<HrExpense> {
    return this.http.post<HrExpense>(`/api/v1/hr/expenses/${id}/approve`, body);
  }

  verifyHrExpenseByFinance(id: number, body: { verifiedBy: string; verified: boolean; remarks?: string }): Observable<HrExpense> {
    return this.http.post<HrExpense>(`/api/v1/hr/expenses/${id}/verify-finance`, body);
  }

  payHrExpense(id: number, body: PaymentInfo): Observable<HrExpense> {
    return this.http.post<HrExpense>(`/api/v1/hr/expenses/${id}/pay`, body);
  }

  deleteHrExpense(id: number): Observable<string> {
    return this.http.delete(`/api/v1/hr/expenses/${id}`, { responseType: 'text' });
  }

  getHrMonthlyReport(year: number, month: number): Observable<any> {
    return this.http.get<any>('/api/v1/hr/reports/monthly', { params: this.toParams({ year, month }) });
  }

  getHrYearlyReport(year: number): Observable<any> {
    return this.http.get<any>('/api/v1/hr/reports/yearly', { params: this.toParams({ year }) });
  }

  getHrCategorySummary(year: number): Observable<any[]> {
    return this.http.get<any[]>('/api/v1/hr/reports/category-summary', { params: this.toParams({ year }) });
  }

  // ==================== ADMIN SERVICE (8083) ====================
  getAdminCategories(): Observable<CategoryInfo[]> {
    return this.http.get<CategoryInfo[]>('/api/v1/admin/expenses/categories');
  }

  getAdminExpenses(filters: { status?: string; category?: string; year?: string | number; month?: string | number } = {}): Observable<AdminExpense[]> {
    return this.http.get<AdminExpense[]>('/api/v1/admin/expenses', { params: this.toParams(filters) });
  }

  createAdminExpense(body: AdminExpense): Observable<AdminExpense> {
    return this.http.post<AdminExpense>('/api/v1/admin/expenses', body);
  }

  verifyAdminBudget(id: number): Observable<AdminExpense> {
    return this.http.post<AdminExpense>(`/api/v1/admin/expenses/${id}/verify-budget`, {});
  }

  approveAdminExpense(id: number, body: { approverName: string; role: string; approved: boolean; remarks?: string }): Observable<AdminExpense> {
    return this.http.post<AdminExpense>(`/api/v1/admin/expenses/${id}/approve`, body);
  }

  executeAdminExpense(id: number, body: { executionNotes: string }): Observable<AdminExpense> {
    return this.http.post<AdminExpense>(`/api/v1/admin/expenses/${id}/execute`, body);
  }

  verifyAdminFinance(id: number, body: { verifiedBy: string; verified: boolean; remarks?: string }): Observable<AdminExpense> {
    return this.http.post<AdminExpense>(`/api/v1/admin/expenses/${id}/verify-finance`, body);
  }

  payAdminExpense(id: number, body: PaymentInfo): Observable<AdminExpense> {
    return this.http.post<AdminExpense>(`/api/v1/admin/expenses/${id}/pay`, body);
  }

  deleteAdminExpense(id: number): Observable<string> {
    return this.http.delete(`/api/v1/admin/expenses/${id}`, { responseType: 'text' });
  }

  getAdminBudgets(): Observable<AdminBudget[]> {
    return this.http.get<AdminBudget[]>('/api/v1/admin/budgets');
  }

  createAdminBudget(body: AdminBudget): Observable<AdminBudget> {
    return this.http.post<AdminBudget>('/api/v1/admin/budgets', body);
  }

  updateAdminBudget(id: number, body: AdminBudget): Observable<AdminBudget> {
    return this.http.put<AdminBudget>(`/api/v1/admin/budgets/${id}`, body);
  }

  getAdminLedger(filters: { expenseId?: string | number; entryType?: string } = {}): Observable<LedgerEntry[]> {
    return this.http.get<LedgerEntry[]>('/api/v1/admin/ledger', { params: this.toParams(filters) });
  }

  getAdminMonthlyReport(year: number, month: number): Observable<any> {
    return this.http.get<any>('/api/v1/admin/reports/monthly', { params: this.toParams({ year, month }) });
  }

  getAdminYearlyReport(year: number): Observable<any> {
    return this.http.get<any>('/api/v1/admin/reports/yearly', { params: this.toParams({ year }) });
  }

  getAdminCategorySummary(year: number): Observable<any[]> {
    return this.http.get<any[]>('/api/v1/admin/reports/category-summary', { params: this.toParams({ year }) });
  }

  // ==================== FINANCE HEAD SERVICE (8084) ====================
  getFinanceBills(filters: { department?: string; status?: string; category?: string; year?: string | number; month?: string | number } = {}): Observable<FinanceBill[]> {
    return this.http.get<FinanceBill[]>('/api/v1/finance/bills', { params: this.toParams(filters) });
  }

  getPendingFinanceBills(): Observable<FinanceBill[]> {
    return this.http.get<FinanceBill[]>('/api/v1/finance/bills/pending');
  }

  submitFinanceBill(body: FinanceBill): Observable<FinanceBill> {
    return this.http.post<FinanceBill>('/api/v1/finance/bills', body);
  }

  approveFinanceBill(id: number, body: { financeHeadName: string; remarks?: string }): Observable<FinanceBill> {
    return this.http.post<FinanceBill>(`/api/v1/finance/bills/${id}/approve`, body);
  }

  rejectFinanceBill(id: number, body: { financeHeadName: string; remarks?: string }): Observable<FinanceBill> {
    return this.http.post<FinanceBill>(`/api/v1/finance/bills/${id}/reject`, body);
  }

  bulkApproveFinanceBills(body: { billIds: number[]; financeHeadName: string; remarks?: string }): Observable<FinanceBill[]> {
    return this.http.post<FinanceBill[]>('/api/v1/finance/bills/bulk-approve', body);
  }

  payFinanceBill(id: number, body: { paymentMode: string; paymentReference: string; paymentDate: string; paidBy: string; remarks?: string }): Observable<FinanceBill> {
    return this.http.post<FinanceBill>(`/api/v1/finance/bills/${id}/pay`, body);
  }

  getFinanceBillAuditLogs(id: number): Observable<AuditLog[]> {
    return this.http.get<AuditLog[]>(`/api/v1/finance/bills/${id}/audit-logs`);
  }

  deleteFinanceBill(id: number): Observable<string> {
    return this.http.delete(`/api/v1/finance/bills/${id}`, { responseType: 'text' });
  }

  getFinanceBudgets(year?: number | string): Observable<FinanceBudget[]> {
    return this.http.get<FinanceBudget[]>('/api/v1/finance/budgets', { params: this.toParams({ year }) });
  }

  createFinanceBudget(body: FinanceBudget): Observable<FinanceBudget> {
    return this.http.post<FinanceBudget>('/api/v1/finance/budgets', body);
  }

  updateFinanceBudget(id: number, body: FinanceBudget): Observable<FinanceBudget> {
    return this.http.put<FinanceBudget>(`/api/v1/finance/budgets/${id}`, body);
  }

  getFinanceAuditLogs(filters: { department?: string; action?: string } = {}): Observable<AuditLog[]> {
    return this.http.get<AuditLog[]>('/api/v1/finance/audit-logs', { params: this.toParams(filters) });
  }

  syncDepartment(department: 'employee' | 'hr' | 'admin'): Observable<any> {
    return this.http.post<any>(`/api/v1/finance/sync/${department}`, {});
  }

  getFinanceDashboard(year: number): Observable<any> {
    return this.http.get<any>('/api/v1/finance/reports/dashboard', { params: this.toParams({ year }) });
  }

  getFinanceMonthlyReport(year: number, month: number): Observable<any> {
    return this.http.get<any>('/api/v1/finance/reports/monthly', { params: this.toParams({ year, month }) });
  }

  getFinanceYearlyReport(year: number): Observable<any> {
    return this.http.get<any>('/api/v1/finance/reports/yearly', { params: this.toParams({ year }) });
  }

  getFinanceDepartmentReport(department: string, year: number): Observable<any> {
    return this.http.get<any>('/api/v1/finance/reports/department', { params: this.toParams({ department, year }) });
  }

  getFinanceCategorySummary(year: number, department?: string): Observable<any[]> {
    return this.http.get<any[]>('/api/v1/finance/reports/category-summary', { params: this.toParams({ year, department }) });
  }
}
