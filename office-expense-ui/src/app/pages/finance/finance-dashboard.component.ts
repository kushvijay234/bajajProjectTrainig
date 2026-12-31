import { Component, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService, NotificationService } from '../../services/api.service';
import { extractErrorMessage } from '../../models/models';

@Component({
  selector: 'app-finance-dashboard',
  imports: [ReactiveFormsModule, CurrencyPipe],
  template: `
    <div class="page-header">
      <div>
        <h1>Finance Head Dashboard</h1>
        <p class="page-subtitle">Consolidated expenditure and budget summary across Employee, HR, and Admin modules.</p>
      </div>
      <form [formGroup]="yearForm" (ngSubmit)="loadDashboard()" class="filter-bar" style="margin-bottom:0">
        <div class="form-group" style="min-width:110px">
          <label>Year</label>
          <input type="number" formControlName="year" />
        </div>
        <button type="submit" class="btn btn-secondary">Load</button>
      </form>
    </div>

    @if (dashboard(); as d) {
      <div class="stats-grid">
        <div class="stat-card">
          <div class="stat-label">Total Bills</div>
          <div class="stat-value">{{ d.totalBills }}</div>
          <div class="stat-sub">Year {{ d.year }}</div>
        </div>
        <div class="stat-card">
          <div class="stat-label">Pending Approval</div>
          <div class="stat-value">{{ d.pendingApprovalCount }}</div>
          <div class="stat-sub">{{ d.pendingApprovalAmount | currency:'INR' }}</div>
        </div>
        <div class="stat-card">
          <div class="stat-label">Approved (Awaiting Pay)</div>
          <div class="stat-value">{{ d.approvedAwaitingPaymentCount }}</div>
          <div class="stat-sub">{{ d.approvedAwaitingPaymentAmount | currency:'INR' }}</div>
        </div>
        <div class="stat-card">
          <div class="stat-label">Total Paid ({{ d.paidCount }} bills)</div>
          <div class="stat-value">{{ d.totalPaidAmount | currency:'INR' }}</div>
          <div class="stat-sub">Rejected: {{ d.rejectedCount }}</div>
        </div>
        <div class="stat-card">
          <div class="stat-label">Total Allocated Budget</div>
          <div class="stat-value">{{ d.totalAllocatedBudget | currency:'INR' }}</div>
          <div class="stat-sub">Available: {{ d.totalAvailableBudget | currency:'INR' }}</div>
        </div>
        <div class="stat-card">
          <div class="stat-label">Overall Utilization</div>
          <div class="stat-value">{{ d.overallUtilizationPercent }}%</div>
          <div class="progress"><div class="progress-fill" [style.width.%]="d.overallUtilizationPercent || 0"></div></div>
        </div>
      </div>

      <div class="card">
        <h2 class="card-title">Department Breakdown</h2>
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Department</th>
                <th class="text-right">Bills</th>
                <th class="text-right">Pending</th>
                <th class="text-right">Approved</th>
                <th class="text-right">Paid</th>
                <th class="text-right">Paid Amount</th>
                <th class="text-right">Allocated</th>
                <th class="text-right">Available</th>
                <th>Utilization</th>
              </tr>
            </thead>
            <tbody>
              @for (dept of d.departments; track dept.department) {
                <tr>
                  <td><strong>{{ dept.department }}</strong></td>
                  <td class="text-right">{{ dept.totalBills }}</td>
                  <td class="text-right">{{ dept.pendingBills }}</td>
                  <td class="text-right">{{ dept.approvedBills }}</td>
                  <td class="text-right">{{ dept.paidBills }}</td>
                  <td class="text-right">{{ dept.paidAmount | currency:'INR' }}</td>
                  <td class="text-right">{{ dept.allocatedBudget | currency:'INR' }}</td>
                  <td class="text-right">{{ dept.availableBudget | currency:'INR' }}</td>
                  <td style="min-width:110px">
                    {{ dept.budgetUtilizationPercent }}%
                    <div class="progress"><div class="progress-fill" [style.width.%]="dept.budgetUtilizationPercent || 0"></div></div>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </div>
    } @else {
      <div class="card empty-state">No dashboard data loaded yet. Ensure Finance Head Service (port 8084) is running.</div>
    }
  `
})
export class FinanceDashboardComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notify = inject(NotificationService);
  private readonly fb = inject(FormBuilder);

  readonly dashboard = signal<any | null>(null);
  readonly yearForm = this.fb.nonNullable.group({
    year: [new Date().getFullYear(), Validators.required]
  });

  ngOnInit(): void {
    this.loadDashboard();
  }

  loadDashboard(): void {
    const { year } = this.yearForm.getRawValue();
    this.api.getFinanceDashboard(year).subscribe({
      next: data => this.dashboard.set(data),
      error: err => this.notify.showError(extractErrorMessage(err))
    });
  }
}
