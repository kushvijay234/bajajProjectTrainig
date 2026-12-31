import { Component, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService, NotificationService } from '../../services/api.service';
import { extractErrorMessage } from '../../models/models';

@Component({
  selector: 'app-finance-reports',
  imports: [ReactiveFormsModule, CurrencyPipe],
  template: `
    <div class="page-header">
      <div>
        <h1>Consolidated Financial Reports</h1>
        <p class="page-subtitle">Monthly, yearly, department-wise, and category-wise reports across Employee, HR, and Admin.</p>
      </div>
    </div>

    <div class="tabs">
      <button type="button" class="tab-btn" [class.active]="tab() === 'monthly'" (click)="switchTab('monthly')">Monthly</button>
      <button type="button" class="tab-btn" [class.active]="tab() === 'yearly'" (click)="switchTab('yearly')">Yearly</button>
      <button type="button" class="tab-btn" [class.active]="tab() === 'department'" (click)="switchTab('department')">By Department</button>
      <button type="button" class="tab-btn" [class.active]="tab() === 'category'" (click)="switchTab('category')">Category Summary</button>
    </div>

    <div class="card">
      <form [formGroup]="form" (ngSubmit)="loadReport()" class="filter-bar">
        <div class="form-group">
          <label>Year *</label>
          <input type="number" formControlName="year" />
        </div>
        @if (tab() === 'monthly') {
          <div class="form-group">
            <label>Month (1-12) *</label>
            <input type="number" min="1" max="12" formControlName="month" />
          </div>
        }
        @if (tab() === 'department' || tab() === 'category') {
          <div class="form-group">
            <label>Department {{ tab() === 'department' ? '*' : '(optional)' }}</label>
            <select formControlName="department">
              @if (tab() === 'category') {
                <option value="">All</option>
              }
              <option value="EMPLOYEE">EMPLOYEE</option>
              <option value="HR">HR</option>
              <option value="ADMIN">ADMIN</option>
            </select>
          </div>
        }
        <button type="submit" class="btn btn-primary">Generate Report</button>
      </form>
    </div>

    @if (tab() === 'monthly' && report(); as r) {
      <div class="stats-grid">
        <div class="stat-card"><div class="stat-label">Total Bills</div><div class="stat-value">{{ r.totalBillsCount }}</div></div>
        <div class="stat-card"><div class="stat-label">Submitted</div><div class="stat-value">{{ r.totalSubmittedAmount | currency:'INR' }}</div></div>
        <div class="stat-card"><div class="stat-label">Pending</div><div class="stat-value">{{ r.totalPendingAmount | currency:'INR' }}</div></div>
        <div class="stat-card"><div class="stat-label">Approved</div><div class="stat-value">{{ r.totalApprovedAmount | currency:'INR' }}</div></div>
        <div class="stat-card"><div class="stat-label">Paid</div><div class="stat-value">{{ r.totalPaidAmount | currency:'INR' }}</div></div>
      </div>
      <div class="card">
        <h2 class="card-title">Department Breakdown</h2>
        <div class="table-wrap">
          <table>
            <thead><tr><th>Department</th><th class="text-right">Bills</th><th class="text-right">Submitted</th><th class="text-right">Paid</th></tr></thead>
            <tbody>
              @for (d of r.departmentBreakdown; track d.department) {
                <tr>
                  <td><strong>{{ d.department }}</strong></td>
                  <td class="text-right">{{ d.totalBills }}</td>
                  <td class="text-right">{{ d.totalSubmittedAmount | currency:'INR' }}</td>
                  <td class="text-right">{{ d.paidAmount | currency:'INR' }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </div>
    }

    @if (tab() === 'yearly' && report(); as r) {
      <div class="stats-grid">
        <div class="stat-card"><div class="stat-label">Allocated Budget</div><div class="stat-value">{{ r.totalAllocatedBudget | currency:'INR' }}</div></div>
        <div class="stat-card"><div class="stat-label">Spent</div><div class="stat-value">{{ r.totalSpentAmount | currency:'INR' }}</div></div>
        <div class="stat-card"><div class="stat-label">Available</div><div class="stat-value">{{ r.totalAvailableBudget | currency:'INR' }}</div></div>
        <div class="stat-card"><div class="stat-label">Utilization</div><div class="stat-value">{{ r.overallUtilizationPercent }}%</div></div>
      </div>
      <div class="card">
        <h2 class="card-title">Monthly Paid Trend</h2>
        <div class="table-wrap">
          <table>
            <thead><tr><th>Month</th><th class="text-right">Paid Amount</th></tr></thead>
            <tbody>
              @for (m of months; track m) {
                <tr><td>Month {{ m }}</td><td class="text-right">{{ r.monthlyPaidTotals[m] | currency:'INR' }}</td></tr>
              }
            </tbody>
          </table>
        </div>
      </div>
      <div class="card">
        <h2 class="card-title">Department Breakdown</h2>
        <div class="table-wrap">
          <table>
            <thead><tr><th>Department</th><th class="text-right">Bills</th><th class="text-right">Paid</th><th class="text-right">Allocated</th><th class="text-right">Utilization</th></tr></thead>
            <tbody>
              @for (d of r.departmentBreakdown; track d.department) {
                <tr>
                  <td><strong>{{ d.department }}</strong></td>
                  <td class="text-right">{{ d.totalBills }}</td>
                  <td class="text-right">{{ d.paidAmount | currency:'INR' }}</td>
                  <td class="text-right">{{ d.allocatedBudget | currency:'INR' }}</td>
                  <td class="text-right">{{ d.budgetUtilizationPercent }}%</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </div>
    }

    @if (tab() === 'department' && report(); as r) {
      <div class="stats-grid">
        <div class="stat-card"><div class="stat-label">Department</div><div class="stat-value">{{ r.department }}</div></div>
        <div class="stat-card"><div class="stat-label">Total Bills</div><div class="stat-value">{{ r.summary.totalBills }}</div></div>
        <div class="stat-card"><div class="stat-label">Paid Amount</div><div class="stat-value">{{ r.summary.paidAmount | currency:'INR' }}</div></div>
        <div class="stat-card"><div class="stat-label">Available Budget</div><div class="stat-value">{{ r.summary.availableBudget | currency:'INR' }}</div></div>
      </div>
      <div class="card">
        <h2 class="card-title">Monthly Paid Totals</h2>
        <div class="table-wrap">
          <table>
            <thead><tr><th>Month</th><th class="text-right">Paid Amount</th></tr></thead>
            <tbody>
              @for (m of months; track m) {
                <tr><td>Month {{ m }}</td><td class="text-right">{{ r.monthlyPaidTotals[m] | currency:'INR' }}</td></tr>
              }
            </tbody>
          </table>
        </div>
      </div>
      <div class="card">
        <h2 class="card-title">Category Breakdown</h2>
        <div class="table-wrap">
          <table>
            <thead><tr><th>Category</th><th class="text-right">Bills</th><th class="text-right">Submitted</th><th class="text-right">Paid</th></tr></thead>
            <tbody>
              @for (c of r.categoryBreakdown; track c.category) {
                <tr>
                  <td>{{ c.category }}</td>
                  <td class="text-right">{{ c.billCount }}</td>
                  <td class="text-right">{{ c.totalSubmittedAmount | currency:'INR' }}</td>
                  <td class="text-right">{{ c.totalPaidAmount | currency:'INR' }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </div>
    }

    @if (tab() === 'category' && categories().length > 0) {
      <div class="card">
        <h2 class="card-title">Category Summary</h2>
        <div class="table-wrap">
          <table>
            <thead><tr><th>Category</th><th class="text-right">Bills</th><th class="text-right">Submitted</th><th class="text-right">Paid</th></tr></thead>
            <tbody>
              @for (c of categories(); track c.category) {
                <tr>
                  <td>{{ c.category }}</td>
                  <td class="text-right">{{ c.billCount }}</td>
                  <td class="text-right">{{ c.totalSubmittedAmount | currency:'INR' }}</td>
                  <td class="text-right">{{ c.totalPaidAmount | currency:'INR' }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </div>
    }
  `
})
export class FinanceReportsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notify = inject(NotificationService);
  private readonly fb = inject(FormBuilder);

  readonly months = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12];
  readonly tab = signal<'monthly' | 'yearly' | 'department' | 'category'>('monthly');
  readonly report = signal<any | null>(null);
  readonly categories = signal<any[]>([]);

  readonly form = this.fb.nonNullable.group({
    year: [new Date().getFullYear(), Validators.required],
    month: [new Date().getMonth() + 1],
    department: ['']
  });

  ngOnInit(): void {
    this.loadReport();
  }

  switchTab(t: 'monthly' | 'yearly' | 'department' | 'category'): void {
    this.tab.set(t);
    this.report.set(null);
    this.categories.set([]);
    if (t === 'department' && !this.form.controls.department.value) {
      this.form.controls.department.setValue('HR');
    }
    this.loadReport();
  }

  loadReport(): void {
    const { year, month, department } = this.form.getRawValue();
    if (this.tab() === 'monthly') {
      this.api.getFinanceMonthlyReport(year, month).subscribe({
        next: data => this.report.set(data),
        error: err => this.notify.showError(extractErrorMessage(err))
      });
    } else if (this.tab() === 'yearly') {
      this.api.getFinanceYearlyReport(year).subscribe({
        next: data => this.report.set(data),
        error: err => this.notify.showError(extractErrorMessage(err))
      });
    } else if (this.tab() === 'department') {
      this.api.getFinanceDepartmentReport(department || 'HR', year).subscribe({
        next: data => this.report.set(data),
        error: err => this.notify.showError(extractErrorMessage(err))
      });
    } else {
      this.api.getFinanceCategorySummary(year, department || undefined).subscribe({
        next: data => this.categories.set(data),
        error: err => this.notify.showError(extractErrorMessage(err))
      });
    }
  }
}
