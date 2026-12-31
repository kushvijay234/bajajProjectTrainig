import { Component, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService, NotificationService } from '../../services/api.service';
import { FinanceBudget, extractErrorMessage } from '../../models/models';

@Component({
  selector: 'app-finance-budgets',
  imports: [ReactiveFormsModule, CurrencyPipe],
  template: `
    <div class="page-header">
      <div>
        <h1>Department Budgets</h1>
        <p class="page-subtitle">Allocate and update yearly budgets for EMPLOYEE, HR, and ADMIN modules.</p>
      </div>
      <button type="button" class="btn btn-primary" (click)="openCreate()">+ Allocate Budget</button>
    </div>

    @if (showForm()) {
      <div class="card">
        <h2 class="card-title">
          <span>{{ editingId() ? 'Update Department Budget' : 'Allocate Department Budget' }}</span>
          <button type="button" class="btn btn-secondary btn-sm" (click)="showForm.set(false)">Close</button>
        </h2>
        <form [formGroup]="form" (ngSubmit)="saveBudget()">
          <div class="form-grid">
            <div class="form-group">
              <label>Department *</label>
              <select formControlName="department">
                <option value="EMPLOYEE">EMPLOYEE</option>
                <option value="HR">HR</option>
                <option value="ADMIN">ADMIN</option>
              </select>
            </div>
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
              <input formControlName="notes" placeholder="Optional note" />
            </div>
          </div>
          <div class="form-actions">
            <button type="submit" class="btn btn-primary" [disabled]="form.invalid || saving()">
              {{ editingId() ? 'Update Budget' : 'Save Budget' }}
            </button>
          </div>
        </form>
      </div>
    }

    <div class="card">
      <form [formGroup]="filterForm" (ngSubmit)="loadBudgets()" class="filter-bar">
        <div class="form-group">
          <label>Filter by Year</label>
          <input type="number" formControlName="year" placeholder="All years" />
        </div>
        <button type="submit" class="btn btn-secondary">Filter</button>
        <button type="button" class="btn btn-secondary" (click)="filterForm.reset({ year: '' }); loadBudgets()">Reset</button>
      </form>

      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Department</th>
              <th>Year</th>
              <th class="text-right">Allocated</th>
              <th class="text-right">Spent</th>
              <th class="text-right">Available</th>
              <th>Utilization</th>
              <th>Notes</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            @if (budgets().length === 0) {
              <tr><td colspan="8" class="empty-state">No department budgets found.</td></tr>
            } @else {
              @for (b of budgets(); track b.id) {
                <tr>
                  <td><strong>{{ b.department }}</strong></td>
                  <td>{{ b.budgetYear }}</td>
                  <td class="text-right">{{ b.allocatedAmount | currency:'INR' }}</td>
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
export class FinanceBudgetsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notify = inject(NotificationService);
  private readonly fb = inject(FormBuilder);

  readonly budgets = signal<FinanceBudget[]>([]);
  readonly showForm = signal(false);
  readonly saving = signal(false);
  readonly editingId = signal<number | null>(null);

  readonly filterForm = this.fb.nonNullable.group({ year: [''] });
  readonly form = this.fb.nonNullable.group({
    department: ['EMPLOYEE', Validators.required],
    budgetYear: [new Date().getFullYear(), Validators.required],
    allocatedAmount: [0, [Validators.required, Validators.min(0.01)]],
    notes: ['']
  });

  ngOnInit(): void {
    this.loadBudgets();
  }

  loadBudgets(): void {
    const { year } = this.filterForm.getRawValue();
    this.api.getFinanceBudgets(year || undefined).subscribe({
      next: data => this.budgets.set(data),
      error: err => this.notify.showError(extractErrorMessage(err))
    });
  }

  openCreate(): void {
    this.editingId.set(null);
    this.form.controls.department.enable();
    this.form.reset({ department: 'EMPLOYEE', budgetYear: new Date().getFullYear(), allocatedAmount: 0, notes: '' });
    this.showForm.set(true);
  }

  editBudget(b: FinanceBudget): void {
    this.editingId.set(b.id ?? null);
    this.form.reset({ department: b.department, budgetYear: b.budgetYear, allocatedAmount: b.allocatedAmount, notes: b.notes || '' });
    this.form.controls.department.disable();
    this.showForm.set(true);
  }

  saveBudget(): void {
    if (this.form.invalid) return;
    this.saving.set(true);
    const body = this.form.getRawValue();
    const id = this.editingId();
    const obs = id ? this.api.updateFinanceBudget(id, body) : this.api.createFinanceBudget(body);
    obs.subscribe({
      next: () => {
        this.saving.set(false);
        this.showForm.set(false);
        this.notify.showSuccess(id ? 'Budget updated.' : 'Budget created.');
        this.loadBudgets();
      },
      error: err => {
        this.saving.set(false);
        this.notify.showError(extractErrorMessage(err));
      }
    });
  }
}
