import { Component, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService, NotificationService } from '../../services/api.service';
import { AdminBudget, extractErrorMessage } from '../../models/models';

@Component({
  selector: 'app-admin-budgets',
  imports: [ReactiveFormsModule, CurrencyPipe],
  template: `
    <div class="page-header">
      <div>
        <h1>Admin Department Budgets</h1>
        <p class="page-subtitle">Create and update yearly operational budgets for the Admin department.</p>
      </div>
      <button type="button" class="btn btn-primary" (click)="openCreate()">+ Add Budget</button>
    </div>

    @if (showForm()) {
      <div class="card">
        <h2 class="card-title">
          <span>{{ editingId() ? 'Update Admin Budget' : 'Create Admin Budget' }}</span>
          <button type="button" class="btn btn-secondary btn-sm" (click)="showForm.set(false)">Close</button>
        </h2>
        <form [formGroup]="form" (ngSubmit)="saveBudget()">
          <div class="form-grid">
            <div class="form-group">
              <label>Budget Year *</label>
              <input type="number" formControlName="budgetYear" [readonly]="editingId() !== null" />
            </div>
            <div class="form-group">
              <label>Allocated Amount (INR) *</label>
              <input type="number" step="0.01" formControlName="allocatedAmount" />
            </div>
            <div class="form-group full">
              <label>Notes</label>
              <input formControlName="notes" placeholder="Optional budget description" />
            </div>
          </div>
          <div class="form-actions">
            <button type="submit" class="btn btn-primary" [disabled]="form.invalid || saving()">
              {{ editingId() ? 'Update Budget' : 'Create Budget' }}
            </button>
          </div>
        </form>
      </div>
    }

    <div class="card">
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Year</th>
              <th class="text-right">Allocated</th>
              <th class="text-right">Reserved</th>
              <th class="text-right">Spent</th>
              <th class="text-right">Available</th>
              <th>Utilization</th>
              <th>Notes</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            @if (budgets().length === 0) {
              <tr><td colspan="8" class="empty-state">No budgets configured yet.</td></tr>
            } @else {
              @for (b of budgets(); track b.id) {
                <tr>
                  <td><strong>{{ b.budgetYear }}</strong></td>
                  <td class="text-right">{{ b.allocatedAmount | currency:'INR' }}</td>
                  <td class="text-right">{{ b.reservedAmount | currency:'INR' }}</td>
                  <td class="text-right">{{ b.spentAmount | currency:'INR' }}</td>
                  <td class="text-right">{{ b.availableAmount | currency:'INR' }}</td>
                  <td style="min-width:120px">
                    {{ b.utilizationPercent }}%
                    <div class="progress"><div class="progress-fill" [style.width.%]="b.utilizationPercent || 0"></div></div>
                  </td>
                  <td>{{ b.notes || '-' }}</td>
                  <td><button type="button" class="btn btn-secondary btn-sm" (click)="editBudget(b)">Edit</button></td>
                </tr>
              }
            }
          </tbody>
        </table>
      </div>
    </div>
  `
})
export class AdminBudgetsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notify = inject(NotificationService);
  private readonly fb = inject(FormBuilder);

  readonly budgets = signal<AdminBudget[]>([]);
  readonly showForm = signal(false);
  readonly saving = signal(false);
  readonly editingId = signal<number | null>(null);

  readonly form = this.fb.nonNullable.group({
    budgetYear: [new Date().getFullYear(), Validators.required],
    allocatedAmount: [0, [Validators.required, Validators.min(0.01)]],
    notes: ['']
  });

  ngOnInit(): void {
    this.loadBudgets();
  }

  loadBudgets(): void {
    this.api.getAdminBudgets().subscribe({
      next: data => this.budgets.set(data),
      error: err => this.notify.showError(extractErrorMessage(err))
    });
  }

  openCreate(): void {
    this.editingId.set(null);
    this.form.reset({ budgetYear: new Date().getFullYear(), allocatedAmount: 0, notes: '' });
    this.showForm.set(true);
  }

  editBudget(b: AdminBudget): void {
    this.editingId.set(b.id ?? null);
    this.form.reset({ budgetYear: b.budgetYear, allocatedAmount: b.allocatedAmount, notes: b.notes || '' });
    this.showForm.set(true);
  }

  saveBudget(): void {
    if (this.form.invalid) return;
    this.saving.set(true);
    const body = this.form.getRawValue();
    const id = this.editingId();
    const obs = id ? this.api.updateAdminBudget(id, body) : this.api.createAdminBudget(body);
    obs.subscribe({
      next: () => {
        this.saving.set(false);
        this.showForm.set(false);
        this.notify.showSuccess(id ? 'Admin budget updated.' : 'Admin budget created.');
        this.loadBudgets();
      },
      error: err => {
        this.saving.set(false);
        this.notify.showError(extractErrorMessage(err));
      }
    });
  }
}
