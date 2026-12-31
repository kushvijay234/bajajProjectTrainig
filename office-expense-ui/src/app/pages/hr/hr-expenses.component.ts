import { Component, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService, NotificationService } from '../../services/api.service';
import { CategoryInfo, HrExpense, extractErrorMessage, statusBadgeClass } from '../../models/models';

type HrAction = 'approve' | 'verify-finance' | 'pay';

@Component({
  selector: 'app-hr-expenses',
  imports: [ReactiveFormsModule, CurrencyPipe],
  template: `
    <div class="page-header">
      <div>
        <h1>HR Department Expenses</h1>
        <p class="page-subtitle">Manage recruitment, training, welfare, engagement, onboarding, payroll, and recognition expenses.</p>
      </div>
      <button type="button" class="btn btn-primary" (click)="showForm.set(!showForm())">
        {{ showForm() ? 'Close Form' : '+ Add HR Expense' }}
      </button>
    </div>

    @if (showForm()) {
      <div class="card">
        <h2 class="card-title">Initiate HR Expense</h2>
        <form [formGroup]="form" (ngSubmit)="createExpense()">
          <div class="form-grid">
            <div class="form-group">
              <label>Title *</label>
              <input formControlName="title" placeholder="e.g. Q4 Star Performer Awards" />
            </div>
            <div class="form-group">
              <label>Category *</label>
              <select formControlName="category">
                <option value="">Select category</option>
                @for (cat of categories(); track cat.code) {
                  <option [value]="cat.code">{{ cat.displayName }}</option>
                }
              </select>
            </div>
            <div class="form-group">
              <label>Amount (INR) *</label>
              <input type="number" step="0.01" formControlName="amount" />
            </div>
            <div class="form-group">
              <label>Expense Date *</label>
              <input type="date" formControlName="expenseDate" />
            </div>
            <div class="form-group">
              <label>Requested By *</label>
              <input formControlName="requestedBy" placeholder="e.g. Anjali Mehta" />
            </div>
            <div class="form-group">
              <label>Event / Program Name</label>
              <input formControlName="eventOrProgramName" placeholder="Optional program name" />
            </div>
            <div class="form-group">
              <label>Employee Count</label>
              <input type="number" min="0" formControlName="employeeCount" placeholder="Optional" />
            </div>
            <div class="form-group full">
              <label>Purpose *</label>
              <textarea formControlName="purpose" placeholder="Describe the HR expenditure purpose"></textarea>
            </div>
          </div>
          <div class="form-actions">
            <button type="submit" class="btn btn-primary" [disabled]="form.invalid || saving()">
              {{ saving() ? 'Saving...' : 'Create HR Expense' }}
            </button>
            <button type="button" class="btn btn-secondary" (click)="resetCreateForm()">Reset</button>
          </div>
        </form>
      </div>
    }

    @if (activeExpense(); as exp) {
      <div class="action-panel">
        <h2 class="card-title">
          <span>
            @switch (activeAction()) {
              @case ('approve') { HR Head Approval — {{ exp.expenseCode }} }
              @case ('verify-finance') { Finance Verification — {{ exp.expenseCode }} }
              @case ('pay') { Process Payment — {{ exp.expenseCode }} ({{ exp.amount | currency:'INR' }}) }
            }
          </span>
          <button type="button" class="btn btn-secondary btn-sm" (click)="closeAction()">Cancel</button>
        </h2>

        @if (activeAction() === 'pay') {
          <form [formGroup]="payForm" (ngSubmit)="submitPayment()">
            <div class="form-grid">
              <div class="form-group">
                <label>Payment Mode *</label>
                <select formControlName="paymentMode">
                  <option value="BANK">BANK</option>
                  <option value="UPI">UPI</option>
                  <option value="CASH">CASH</option>
                  <option value="CHEQUE">CHEQUE</option>
                </select>
              </div>
              <div class="form-group">
                <label>Payment Reference *</label>
                <input formControlName="paymentReference" placeholder="e.g. NEFT-HR-001" />
              </div>
              <div class="form-group">
                <label>Payment Date *</label>
                <input type="date" formControlName="paymentDate" />
              </div>
              <div class="form-group">
                <label>Paid By *</label>
                <input formControlName="paidBy" />
              </div>
              <div class="form-group full">
                <label>Remarks</label>
                <input formControlName="remarks" />
              </div>
            </div>
            <div class="form-actions">
              <button type="submit" class="btn btn-primary" [disabled]="payForm.invalid || saving()">Confirm Payment</button>
            </div>
          </form>
        } @else {
          <form [formGroup]="actionForm" (ngSubmit)="submitAction()">
            <div class="form-grid">
              <div class="form-group">
                <label>{{ activeAction() === 'approve' ? 'Approved By' : 'Verified By' }} *</label>
                <input formControlName="actorName" />
              </div>
              <div class="form-group">
                <label>Decision *</label>
                <select formControlName="decision">
                  <option [ngValue]="true">{{ activeAction() === 'approve' ? 'Approve' : 'Verify & Proceed' }}</option>
                  <option [ngValue]="false">Reject</option>
                </select>
              </div>
              <div class="form-group full">
                <label>Remarks</label>
                <input formControlName="remarks" />
              </div>
            </div>
            <div class="form-actions">
              <button type="submit" class="btn btn-primary" [disabled]="actionForm.invalid || saving()">Submit Decision</button>
            </div>
          </form>
        }
      </div>
    }

    <div class="card">
      <form [formGroup]="filterForm" (ngSubmit)="loadExpenses()" class="filter-bar">
        <div class="form-group">
          <label>Status</label>
          <select formControlName="status">
            <option value="">All</option>
            <option value="INITIATED">INITIATED</option>
            <option value="HR_HEAD_APPROVED">HR_HEAD_APPROVED</option>
            <option value="FINANCE_VERIFIED">FINANCE_VERIFIED</option>
            <option value="REJECTED">REJECTED</option>
            <option value="PAID">PAID</option>
          </select>
        </div>
        <div class="form-group">
          <label>Category</label>
          <select formControlName="category">
            <option value="">All</option>
            @for (cat of categories(); track cat.code) {
              <option [value]="cat.code">{{ cat.code }}</option>
            }
          </select>
        </div>
        <div class="form-group">
          <label>Year</label>
          <input type="number" formControlName="year" placeholder="2026" />
        </div>
        <div class="form-group">
          <label>Month</label>
          <input type="number" min="1" max="12" formControlName="month" placeholder="1-12" />
        </div>
        <button type="submit" class="btn btn-secondary">Filter</button>
        <button type="button" class="btn btn-secondary" (click)="resetFilters()">Reset</button>
      </form>

      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Code</th>
              <th>Title / Program</th>
              <th>Category</th>
              <th>Requested By</th>
              <th class="text-right">Amount</th>
              <th>Date</th>
              <th>Status</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            @if (loading()) {
              <tr><td colspan="8" class="empty-state">Loading HR expenses...</td></tr>
            } @else if (expenses().length === 0) {
              <tr><td colspan="8" class="empty-state">No HR expenses found.</td></tr>
            } @else {
              @for (e of expenses(); track e.id) {
                <tr>
                  <td class="mono">{{ e.expenseCode }}</td>
                  <td>
                    {{ e.title }}
                    @if (e.eventOrProgramName) {
                      <div class="stat-sub">{{ e.eventOrProgramName }} {{ e.employeeCount ? '(' + e.employeeCount + ' employees)' : '' }}</div>
                    }
                  </td>
                  <td>{{ e.category }}</td>
                  <td>{{ e.requestedBy }}</td>
                  <td class="text-right">{{ e.amount | currency:'INR' }}</td>
                  <td>{{ e.expenseDate }}</td>
                  <td><span [class]="badge(e.status)">{{ e.status }}</span></td>
                  <td>
                    <div class="actions-cell">
                      @if (e.status === 'INITIATED') {
                        <button type="button" class="btn btn-success btn-sm" (click)="openAction(e, 'approve')">Approve / Reject</button>
                      }
                      @if (e.status === 'HR_HEAD_APPROVED') {
                        <button type="button" class="btn btn-secondary btn-sm" (click)="openAction(e, 'verify-finance')">Finance Verify</button>
                      }
                      @if (e.status === 'FINANCE_VERIFIED') {
                        <button type="button" class="btn btn-primary btn-sm" (click)="openAction(e, 'pay')">Pay</button>
                      }
                      @if (e.status === 'INITIATED' || e.status === 'REJECTED') {
                        <button type="button" class="btn btn-danger btn-sm" (click)="deleteExpense(e)">Delete</button>
                      }
                    </div>
                  </td>
                </tr>
              }
            }
          </tbody>
        </table>
      </div>
    </div>
  `
})
export class HrExpensesComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notify = inject(NotificationService);
  private readonly fb = inject(FormBuilder);

  readonly today = new Date().toISOString().slice(0, 10);
  readonly badge = statusBadgeClass;

  readonly expenses = signal<HrExpense[]>([]);
  readonly categories = signal<CategoryInfo[]>([]);
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly showForm = signal(false);
  readonly activeExpense = signal<HrExpense | null>(null);
  readonly activeAction = signal<HrAction | null>(null);

  readonly form = this.fb.nonNullable.group({
    title: ['', Validators.required],
    purpose: ['', Validators.required],
    category: ['', Validators.required],
    eventOrProgramName: [''],
    employeeCount: [null as number | null],
    amount: [0, [Validators.required, Validators.min(0.01)]],
    expenseDate: [this.today, Validators.required],
    requestedBy: ['', Validators.required]
  });

  readonly filterForm = this.fb.nonNullable.group({
    status: [''],
    category: [''],
    year: [''],
    month: ['']
  });

  readonly actionForm = this.fb.nonNullable.group({
    actorName: ['', Validators.required],
    decision: [true, Validators.required],
    remarks: ['']
  });

  readonly payForm = this.fb.nonNullable.group({
    paymentMode: ['BANK', Validators.required],
    paymentReference: ['', Validators.required],
    paymentDate: [this.today, Validators.required],
    paidBy: ['', Validators.required],
    remarks: ['']
  });

  ngOnInit(): void {
    this.api.getHrCategories().subscribe({
      next: data => this.categories.set(data),
      error: err => this.notify.showError(extractErrorMessage(err))
    });
    this.loadExpenses();
  }

  loadExpenses(): void {
    this.loading.set(true);
    this.api.getHrExpenses(this.filterForm.getRawValue()).subscribe({
      next: data => {
        this.expenses.set(data);
        this.loading.set(false);
      },
      error: err => {
        this.notify.showError(extractErrorMessage(err));
        this.loading.set(false);
      }
    });
  }

  resetCreateForm(): void {
    this.form.reset({ title: '', purpose: '', category: '', eventOrProgramName: '', employeeCount: null, amount: 0, expenseDate: this.today, requestedBy: '' });
  }

  resetFilters(): void {
    this.filterForm.reset({ status: '', category: '', year: '', month: '' });
    this.loadExpenses();
  }

  createExpense(): void {
    if (this.form.invalid) return;
    this.saving.set(true);
    this.api.createHrExpense(this.form.getRawValue()).subscribe({
      next: res => {
        this.saving.set(false);
        this.showForm.set(false);
        this.resetCreateForm();
        this.notify.showSuccess(`HR expense ${res.expenseCode} created.`);
        this.loadExpenses();
      },
      error: err => {
        this.saving.set(false);
        this.notify.showError(extractErrorMessage(err));
      }
    });
  }

  openAction(exp: HrExpense, action: HrAction): void {
    this.activeExpense.set(exp);
    this.activeAction.set(action);
    this.actionForm.reset({ actorName: '', decision: true, remarks: '' });
    this.payForm.reset({ paymentMode: 'BANK', paymentReference: '', paymentDate: this.today, paidBy: '', remarks: '' });
  }

  closeAction(): void {
    this.activeExpense.set(null);
    this.activeAction.set(null);
  }

  submitAction(): void {
    const exp = this.activeExpense();
    const action = this.activeAction();
    if (!exp?.id || !action || this.actionForm.invalid) return;
    const { actorName, decision, remarks } = this.actionForm.getRawValue();
    this.saving.set(true);

    const obs = action === 'approve'
      ? this.api.approveHrExpense(exp.id, { approvedBy: actorName, approved: decision, remarks })
      : this.api.verifyHrExpenseByFinance(exp.id, { verifiedBy: actorName, verified: decision, remarks });

    obs.subscribe({
      next: updated => {
        this.saving.set(false);
        this.closeAction();
        this.notify.showSuccess(`HR expense ${updated.expenseCode} updated to ${updated.status}.`);
        this.loadExpenses();
      },
      error: err => {
        this.saving.set(false);
        this.notify.showError(extractErrorMessage(err));
      }
    });
  }

  submitPayment(): void {
    const exp = this.activeExpense();
    if (!exp?.id || this.payForm.invalid) return;
    this.saving.set(true);
    this.api.payHrExpense(exp.id, this.payForm.getRawValue()).subscribe({
      next: updated => {
        this.saving.set(false);
        this.closeAction();
        this.notify.showSuccess(`Payment recorded for ${updated.expenseCode}.`);
        this.loadExpenses();
      },
      error: err => {
        this.saving.set(false);
        this.notify.showError(extractErrorMessage(err));
      }
    });
  }

  deleteExpense(exp: HrExpense): void {
    if (!exp.id || !confirm(`Delete HR expense ${exp.expenseCode}?`)) return;
    this.api.deleteHrExpense(exp.id).subscribe({
      next: msg => {
        this.notify.showSuccess(msg || 'HR expense deleted.');
        this.loadExpenses();
      },
      error: err => this.notify.showError(extractErrorMessage(err))
    });
  }
}
