import { Component, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { ApiService, NotificationService } from '../../services/api.service';
import { AuditLog, extractErrorMessage } from '../../models/models';

@Component({
  selector: 'app-finance-sync',
  imports: [ReactiveFormsModule, CurrencyPipe],
  template: `
    <div class="page-header">
      <div>
        <h1>Cross-Service Sync &amp; Audit Logs</h1>
        <p class="page-subtitle">Pull expenses from Employee (8081), HR (8082), and Admin (8083) services into Finance Head.</p>
      </div>
    </div>

    <div class="card">
      <h2 class="card-title">Sync Department Services</h2>
      <div class="actions-cell">
        <button type="button" class="btn btn-primary" [disabled]="syncing()" (click)="sync('employee')">Sync Employee (8081)</button>
        <button type="button" class="btn btn-primary" [disabled]="syncing()" (click)="sync('hr')">Sync HR (8082)</button>
        <button type="button" class="btn btn-primary" [disabled]="syncing()" (click)="sync('admin')">Sync Admin (8083)</button>
      </div>

      @if (lastSync(); as res) {
        <div class="stats-grid" style="margin-top:16px;margin-bottom:0">
          <div class="stat-card"><div class="stat-label">Department</div><div class="stat-value">{{ res.sourceDepartment }}</div></div>
          <div class="stat-card"><div class="stat-label">Fetched</div><div class="stat-value">{{ res.fetchedCount }}</div></div>
          <div class="stat-card"><div class="stat-label">Imported</div><div class="stat-value">{{ res.importedCount }}</div></div>
          <div class="stat-card"><div class="stat-label">Skipped Existing</div><div class="stat-value">{{ res.skippedExistingCount }}</div></div>
        </div>
      }
    </div>

    <div class="card">
      <h2 class="card-title">Approval &amp; Payment Audit Logs</h2>
      <form [formGroup]="filterForm" (ngSubmit)="loadLogs()" class="filter-bar">
        <div class="form-group">
          <label>Department</label>
          <select formControlName="department">
            <option value="">All</option>
            <option value="EMPLOYEE">EMPLOYEE</option>
            <option value="HR">HR</option>
            <option value="ADMIN">ADMIN</option>
          </select>
        </div>
        <div class="form-group">
          <label>Action</label>
          <select formControlName="action">
            <option value="">All</option>
            <option value="SUBMITTED">SUBMITTED</option>
            <option value="SYNCED">SYNCED</option>
            <option value="APPROVED">APPROVED</option>
            <option value="REJECTED">REJECTED</option>
            <option value="PAID">PAID</option>
          </select>
        </div>
        <button type="submit" class="btn btn-secondary">Filter</button>
        <button type="button" class="btn btn-secondary" (click)="reset()">Reset</button>
      </form>

      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Bill Code</th>
              <th>Dept</th>
              <th>Action</th>
              <th>Action By</th>
              <th class="text-right">Amount</th>
              <th>Remarks</th>
              <th>Time</th>
            </tr>
          </thead>
          <tbody>
            @if (logs().length === 0) {
              <tr><td colspan="7" class="empty-state">No audit logs found.</td></tr>
            } @else {
              @for (l of logs(); track l.id) {
                <tr>
                  <td class="mono">{{ l.billCode }}</td>
                  <td>{{ l.sourceDepartment }}</td>
                  <td><span class="badge badge-verified">{{ l.action }}</span></td>
                  <td>{{ l.actionBy }}</td>
                  <td class="text-right">{{ l.amount | currency:'INR' }}</td>
                  <td>{{ l.remarks || '-' }}</td>
                  <td>{{ l.actionAt }}</td>
                </tr>
              }
            }
          </tbody>
        </table>
      </div>
    </div>
  `
})
export class FinanceSyncComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notify = inject(NotificationService);
  private readonly fb = inject(FormBuilder);

  readonly logs = signal<AuditLog[]>([]);
  readonly lastSync = signal<any | null>(null);
  readonly syncing = signal(false);
  readonly filterForm = this.fb.nonNullable.group({ department: [''], action: [''] });

  ngOnInit(): void {
    this.loadLogs();
  }

  sync(dept: 'employee' | 'hr' | 'admin'): void {
    this.syncing.set(true);
    this.api.syncDepartment(dept).subscribe({
      next: res => {
        this.syncing.set(false);
        this.lastSync.set(res);
        this.notify.showSuccess(`Synced ${res.sourceDepartment}: ${res.importedCount} imported, ${res.skippedExistingCount} skipped.`);
        this.loadLogs();
      },
      error: err => {
        this.syncing.set(false);
        this.notify.showError(extractErrorMessage(err));
      }
    });
  }

  loadLogs(): void {
    this.api.getFinanceAuditLogs(this.filterForm.getRawValue()).subscribe({
      next: data => this.logs.set(data),
      error: err => this.notify.showError(extractErrorMessage(err))
    });
  }

  reset(): void {
    this.filterForm.reset({ department: '', action: '' });
    this.loadLogs();
  }
}
