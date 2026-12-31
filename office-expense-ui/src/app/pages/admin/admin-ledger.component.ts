import { Component, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { ApiService, NotificationService } from '../../services/api.service';
import { LedgerEntry, extractErrorMessage } from '../../models/models';

@Component({
  selector: 'app-admin-ledger',
  imports: [ReactiveFormsModule, CurrencyPipe],
  template: `
    <div class="page-header">
      <div>
        <h1>Admin Ledger</h1>
        <p class="page-subtitle">Expenditure, payable, and payment entries recorded automatically on verification and payment.</p>
      </div>
    </div>

    <div class="card">
      <form [formGroup]="filterForm" (ngSubmit)="loadLedger()" class="filter-bar">
        <div class="form-group">
          <label>Expense ID</label>
          <input type="number" formControlName="expenseId" placeholder="All expenses" />
        </div>
        <div class="form-group">
          <label>Entry Type</label>
          <select formControlName="entryType">
            <option value="">All</option>
            <option value="EXPENDITURE">EXPENDITURE</option>
            <option value="PAYABLE">PAYABLE</option>
            <option value="PAYMENT">PAYMENT</option>
          </select>
        </div>
        <button type="submit" class="btn btn-secondary">Filter</button>
        <button type="button" class="btn btn-secondary" (click)="reset()">Reset</button>
      </form>

      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Date</th>
              <th>Expense Code</th>
              <th>Entry Type</th>
              <th>Category</th>
              <th class="text-right">Debit</th>
              <th class="text-right">Credit</th>
              <th>Reference</th>
              <th>Description</th>
            </tr>
          </thead>
          <tbody>
            @if (entries().length === 0) {
              <tr><td colspan="8" class="empty-state">No ledger entries found.</td></tr>
            } @else {
              @for (l of entries(); track l.id) {
                <tr>
                  <td>{{ l.entryDate }}</td>
                  <td class="mono">{{ l.expenseCode }}</td>
                  <td><span class="badge badge-verified">{{ l.entryType }}</span></td>
                  <td>{{ l.category }}</td>
                  <td class="text-right">{{ l.debitAmount | currency:'INR' }}</td>
                  <td class="text-right">{{ l.creditAmount | currency:'INR' }}</td>
                  <td class="mono">{{ l.referenceNumber || '-' }}</td>
                  <td>{{ l.description }}</td>
                </tr>
              }
            }
          </tbody>
        </table>
      </div>
    </div>
  `
})
export class AdminLedgerComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notify = inject(NotificationService);
  private readonly fb = inject(FormBuilder);

  readonly entries = signal<LedgerEntry[]>([]);
  readonly filterForm = this.fb.nonNullable.group({ expenseId: [''], entryType: [''] });

  ngOnInit(): void {
    this.loadLedger();
  }

  loadLedger(): void {
    this.api.getAdminLedger(this.filterForm.getRawValue()).subscribe({
      next: data => this.entries.set(data),
      error: err => this.notify.showError(extractErrorMessage(err))
    });
  }

  reset(): void {
    this.filterForm.reset({ expenseId: '', entryType: '' });
    this.loadLedger();
  }
}
