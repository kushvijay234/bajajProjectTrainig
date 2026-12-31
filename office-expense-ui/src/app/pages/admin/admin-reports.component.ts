import { Component, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService, NotificationService } from '../../services/api.service';
import { extractErrorMessage } from '../../models/models';

@Component({
  selector: 'app-admin-reports',
  imports: [ReactiveFormsModule, CurrencyPipe],
  template: `
    <div class="page-header">
      <div>
        <h1>Admin Expenditure Reports</h1>
        <p class="page-subtitle">Monthly, yearly budget utilization, and category-wise Admin reports.</p>
      </div>
    </div>

    <div class="tabs">
      <button type="button" class="tab-btn" [class.active]="tab() === 'monthly'" (click)="switchTab('monthly')">Monthly</button>
      <button type="button" class="tab-btn" [class.active]="tab() === 'yearly'" (click)="switchTab('yearly')">Yearly</button>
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
        <button type="submit" class="btn btn-primary">Generate Report</button>
      </form>
    </div>

    @if (tab() === 'monthly' && report(); as r) {
      <div class="stats-grid">
        <div class="stat-card"><div class="stat-label">Total Expenses</div><div class="stat-value">{{ r.totalExpensesCount }}</div></div>
        <div class="stat-card"><div class="stat-label">Total Requested</div><div class="stat-value">{{ r.totalRequestedAmount | currency:'INR' }}</div></div>
        <div class="stat-card"><div class="stat-label">Total Paid</div><div class="stat-value">{{ r.totalPaidAmount | currency:'INR' }}</div></div>
        <div class="stat-card"><div class="stat-label">Total Pending</div><div class="stat-value">{{ r.totalPendingAmount | currency:'INR' }}</div></div>
      </div>
      <div class="card">
        <h2 class="card-title">Category Breakdown</h2>
        <div class="table-wrap">
          <table>
            <thead><tr><th>Category</th><th class="text-right">Count</th><th class="text-right">Requested</th><th class="text-right">Paid</th></tr></thead>
            <tbody>
              @for (row of r.categoryBreakdown; track row.category) {
                <tr>
                  <td>{{ row.category }}</td>
                  <td class="text-right">{{ row.expenseCount }}</td>
                  <td class="text-right">{{ row.totalRequestedAmount | currency:'INR' }}</td>
                  <td class="text-right">{{ row.totalPaidAmount | currency:'INR' }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </div>
    }

    @if (tab() === 'yearly' && report(); as r) {
      <div class="stats-grid">
        <div class="stat-card"><div class="stat-label">Allocated Budget</div><div class="stat-value">{{ r.allocatedBudget | currency:'INR' }}</div></div>
        <div class="stat-card"><div class="stat-label">Spent Amount</div><div class="stat-value">{{ r.spentAmount | currency:'INR' }}</div></div>
        <div class="stat-card"><div class="stat-label">Available Budget</div><div class="stat-value">{{ r.availableBudget | currency:'INR' }}</div></div>
        <div class="stat-card"><div class="stat-label">Utilization</div><div class="stat-value">{{ r.budgetUtilizationPercent }}%</div></div>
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
            <thead><tr><th>Category</th><th class="text-right">Count</th><th class="text-right">Requested</th><th class="text-right">Paid</th></tr></thead>
            <tbody>
              @for (row of r.categoryBreakdown; track row.category) {
                <tr>
                  <td>{{ row.category }}</td>
                  <td class="text-right">{{ row.expenseCount }}</td>
                  <td class="text-right">{{ row.totalRequestedAmount | currency:'INR' }}</td>
                  <td class="text-right">{{ row.totalPaidAmount | currency:'INR' }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </div>
    }

    @if (tab() === 'category' && categories().length > 0) {
      <div class="card">
        <h2 class="card-title">Category Summary ({{ form.controls.year.value }})</h2>
        <div class="table-wrap">
          <table>
            <thead><tr><th>Category</th><th class="text-right">Count</th><th class="text-right">Requested</th><th class="text-right">Paid</th></tr></thead>
            <tbody>
              @for (row of categories(); track row.category) {
                <tr>
                  <td>{{ row.category }}</td>
                  <td class="text-right">{{ row.expenseCount }}</td>
                  <td class="text-right">{{ row.totalRequestedAmount | currency:'INR' }}</td>
                  <td class="text-right">{{ row.totalPaidAmount | currency:'INR' }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </div>
    }
  `
})
export class AdminReportsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notify = inject(NotificationService);
  private readonly fb = inject(FormBuilder);

  readonly months = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12];
  readonly tab = signal<'monthly' | 'yearly' | 'category'>('monthly');
  readonly report = signal<any | null>(null);
  readonly categories = signal<any[]>([]);

  readonly form = this.fb.nonNullable.group({
    year: [new Date().getFullYear(), Validators.required],
    month: [new Date().getMonth() + 1]
  });

  ngOnInit(): void {
    this.loadReport();
  }

  switchTab(t: 'monthly' | 'yearly' | 'category'): void {
    this.tab.set(t);
    this.report.set(null);
    this.categories.set([]);
    this.loadReport();
  }

  loadReport(): void {
    const { year, month } = this.form.getRawValue();
    if (this.tab() === 'monthly') {
      this.api.getAdminMonthlyReport(year, month).subscribe({
        next: data => this.report.set(data),
        error: err => this.notify.showError(extractErrorMessage(err))
      });
    } else if (this.tab() === 'yearly') {
      this.api.getAdminYearlyReport(year).subscribe({
        next: data => this.report.set(data),
        error: err => this.notify.showError(extractErrorMessage(err))
      });
    } else {
      this.api.getAdminCategorySummary(year).subscribe({
        next: data => this.categories.set(data),
        error: err => this.notify.showError(extractErrorMessage(err))
      });
    }
  }
}
