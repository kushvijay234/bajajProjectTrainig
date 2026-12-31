import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService, NotificationService } from '../../services/api.service';
import { AuthService } from '../../services/auth.service';
import { extractErrorMessage } from '../../models/models';

@Component({
  selector: 'app-employee-reports',
  imports: [ReactiveFormsModule, CurrencyPipe],
  template: `
    <div class="page-header">
      <div>
        <h1>{{ isEmployee() ? 'My Expenditure Reports' : 'Employee Expenditure Reports' }}</h1>
        <p class="page-subtitle">
          @if (isEmployee() && auth.user(); as u) {
            {{ u.employeeCode }} &bull; {{ u.fullName }} — Your personal monthly, yearly, and category-wise claim reports.
          } @else {
            Monthly, yearly, category-wise, and individual employee reimbursement reports.
          }
        </p>
      </div>
    </div>

    <div class="tabs">
      <button type="button" class="tab-btn" [class.active]="tab() === 'monthly'" (click)="switchTab('monthly')">Monthly</button>
      <button type="button" class="tab-btn" [class.active]="tab() === 'yearly'" (click)="switchTab('yearly')">Yearly</button>
      <button type="button" class="tab-btn" [class.active]="tab() === 'category'" (click)="switchTab('category')">Category Summary</button>
      @if (!isEmployee()) {
        <button type="button" class="tab-btn" [class.active]="tab() === 'employee'" (click)="switchTab('employee')">By Employee</button>
      }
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
        @if (tab() === 'employee') {
          <div class="form-group">
            <label>Employee ID *</label>
            <input formControlName="employeeId" placeholder="e.g. EMP-101" />
          </div>
        }
        <button type="submit" class="btn btn-primary">Generate Report</button>
      </form>
    </div>

    @if (tab() !== 'category' && report(); as r) {
      <div class="stats-grid">
        <div class="stat-card">
          <div class="stat-label">Total Claims</div>
          <div class="stat-value">{{ r.totalClaimsCount }}</div>
        </div>
        <div class="stat-card">
          <div class="stat-label">Total Claimed</div>
          <div class="stat-value">{{ r.totalClaimedAmount | currency:'INR' }}</div>
        </div>
        <div class="stat-card">
          <div class="stat-label">Total Paid</div>
          <div class="stat-value">{{ r.totalPaidAmount | currency:'INR' }}</div>
        </div>
        <div class="stat-card">
          <div class="stat-label">Total Pending</div>
          <div class="stat-value">{{ r.totalPendingAmount | currency:'INR' }}</div>
        </div>
      </div>

      <div class="card">
        <h2 class="card-title">Category Breakdown</h2>
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Category</th>
                <th class="text-right">Claims</th>
                <th class="text-right">Claimed</th>
                <th class="text-right">Paid</th>
              </tr>
            </thead>
            <tbody>
              @for (row of r.categoryBreakdown; track row.category) {
                <tr>
                  <td>{{ row.category }}</td>
                  <td class="text-right">{{ row.claimCount }}</td>
                  <td class="text-right">{{ row.totalClaimedAmount | currency:'INR' }}</td>
                  <td class="text-right">{{ row.totalPaidAmount | currency:'INR' }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </div>

      @if (tab() === 'yearly' && r.monthlyPaidTotals) {
        <div class="card">
          <h2 class="card-title">Monthly Paid Totals</h2>
          <div class="table-wrap">
            <table>
              <thead>
                <tr><th>Month</th><th class="text-right">Paid Amount</th></tr>
              </thead>
              <tbody>
                @for (m of months; track m) {
                  <tr>
                    <td>Month {{ m }}</td>
                    <td class="text-right">{{ r.monthlyPaidTotals[m] | currency:'INR' }}</td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      }
    }

    @if (tab() === 'category' && categories().length > 0) {
      <div class="card">
        <h2 class="card-title">Category Summary ({{ form.controls.year.value }})</h2>
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Category</th>
                <th class="text-right">Claims</th>
                <th class="text-right">Claimed</th>
                <th class="text-right">Paid</th>
              </tr>
            </thead>
            <tbody>
              @for (row of categories(); track row.category) {
                <tr>
                  <td>{{ row.category }}</td>
                  <td class="text-right">{{ row.claimCount }}</td>
                  <td class="text-right">{{ row.totalClaimedAmount | currency:'INR' }}</td>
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
export class EmployeeReportsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notify = inject(NotificationService);
  private readonly fb = inject(FormBuilder);
  readonly auth = inject(AuthService);
  readonly isEmployee = computed(() => this.auth.hasRole('EMPLOYEE'));

  readonly months = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12];
  readonly tab = signal<'monthly' | 'yearly' | 'category' | 'employee'>('monthly');
  readonly report = signal<any | null>(null);
  readonly categories = signal<any[]>([]);

  readonly form = this.fb.nonNullable.group({
    year: [new Date().getFullYear(), Validators.required],
    month: [new Date().getMonth() + 1],
    employeeId: ['']
  });

  ngOnInit(): void {
    this.loadReport();
  }

  switchTab(t: 'monthly' | 'yearly' | 'category' | 'employee'): void {
    this.tab.set(t);
    this.report.set(null);
    this.categories.set([]);
    if (t !== 'employee') {
      this.loadReport();
    }
  }

  loadReport(): void {
    const { year, month, employeeId } = this.form.getRawValue();
    if (this.tab() === 'monthly') {
      this.api.getEmployeeMonthlyReport(year, month).subscribe({
        next: data => this.report.set(data),
        error: err => this.notify.showError(extractErrorMessage(err))
      });
    } else if (this.tab() === 'yearly') {
      this.api.getEmployeeYearlyReport(year).subscribe({
        next: data => this.report.set(data),
        error: err => this.notify.showError(extractErrorMessage(err))
      });
    } else if (this.tab() === 'category') {
      this.api.getEmployeeCategorySummary(year).subscribe({
        next: data => this.categories.set(data),
        error: err => this.notify.showError(extractErrorMessage(err))
      });
    } else if (this.tab() === 'employee') {
      if (!employeeId.trim()) {
        this.notify.showError('Enter an Employee ID.');
        return;
      }
      this.api.getEmployeeIndividualReport(employeeId.trim(), year).subscribe({
        next: data => this.report.set(data),
        error: err => this.notify.showError(extractErrorMessage(err))
      });
    }
  }
}
