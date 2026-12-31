import { Component, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService, NotificationService } from '../../services/api.service';
import { AdminExpense, CategoryInfo, extractErrorMessage, statusBadgeClass } from '../../models/models';

type AdminAction = 'approve' | 'execute' | 'verify-finance' | 'pay';

@Component({
  selector: 'app-admin-expenses',
  imports: [ReactiveFormsModule, CurrencyPipe],
  template: `
    <div class="page-header">
      <div>
        <h1>Admin Department Expenses</h1>
        <p class="page-subtitle">Office operational expenditure lifecycle: budget check, approval, execution, verification, and payment.</p>
      </div>
      <button type="button" class="btn btn-primary" (click)="showForm.set(!showForm())">
        {{ showForm() ? 'Close Form' : '+ Initiate Expense' }}
      </button>
    </div>

    @if (showForm()) {
      <div class="card">
        <h2 class="card-title">Initiate Admin Expense</h2>
        <form [formGroup]="form" (ngSubmit)="createExpense()">
          <div class="form-grid">
            <div class="form-group">
              <label>Title *</label>
              <input formControlName="title" placeholder="e.g. December Office Rent" />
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
              <input formControlName="requestedBy" placeholder="e.g. Priya Sharma" />
            </div>
            <div class="form-group full">
              <label>Purpose *</label>
              <textarea formControlName="purpose" placeholder="Describe the expense purpose"></textarea>
            </div>
          </div>
          <div class="form-actions">
            <button type="submit" class="btn btn-primary" [disabled]="form.invalid || saving()">
              {{ saving() ? 'Saving...' : 'Create Expense' }}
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
              @case ('approve') { Approval — {{ exp.expenseCode }} ({{ exp.amount | currency:'INR' }}) }
              @case ('execute') { Execute Expense — {{ exp.expenseCode }} }
              @case ('verify-finance') { Finance Verification — {{ exp.expenseCode }} }
              @case ('pay') { Process Payment — {{ exp.expenseCode }} ({{ exp.amount | currency:'INR' }}) }
            }
          </span>
          <button type="button" class="btn btn-secondary btn-sm" (click)="closeAction()">Cancel</button>
        </h2>

        @if (activeAction() === 'approve') {
          <form [formGroup]="approveForm" (ngSubmit)="submitApprove()">
            <div class="form-grid">
              <div class="form-group">
                <label>Approver Name *</label>
                <input formControlName="approverName" />
              </div>
              <div class="form-group">
                <label>Role *</label>
                <select formControlName="role">
                  <option value="DEPARTMENT_HEAD">DEPARTMENT_HEAD</option>
                  <option value="FINANCE_MANAGER">FINANCE_MANAGER</option>
                </select>
              </div>
              <div class="form-group">
                <label>Decision *</label>
                <select formControlName="approved">
                  <option [ngValue]="true">Approve</option>
                  <option [ngValue]="false">Reject</option>
                </select>
              </div>
              <div class="form-group full">
                <label>Remarks</label>
                <input formControlName="remarks" />
              </div>
            </div>
            <div class="form-actions">
              <button type="submit" class="btn btn-primary" [disabled]="approveForm.invalid || saving()">Submit Approval</button>
            </div>
          </form>
        }

        @if (activeAction() === 'execute') {
          <form [formGroup]="executeForm" (ngSubmit)="submitExecute()">
            <div class="form-grid">
              <div class="form-group full">
                <label>Execution Notes *</label>
                <textarea formControlName="executionNotes" placeholder="Purchase / service completion details"></textarea>
              </div>
            </div>
            <div class="form-actions">
              <button type="submit" class="btn btn-primary" [disabled]="executeForm.invalid || saving()">Mark Executed</button>
            </div>
          </form>
        }

        @if (activeAction() === 'verify-finance') {
          <form [formGroup]="verifyForm" (ngSubmit)="submitVerifyFinance()">
            <div class="form-grid">
              <div class="form-group">
                <label>Verified By *</label>
                <input formControlName="verifiedBy" />
              </div>
              <div class="form-group">
                <label>Verified *</label>
                <select formControlName="verified">
                  <option [ngValue]="true">Yes (Book Ledger Entries)</option>
                  <option [ngValue]="false">No</option>
                </select>
              </div>
              <div class="form-group full">
                <label>Remarks</label>
                <input formControlName="remarks" />
              </div>
            </div>
            <div class="form-actions">
              <button type="submit" class="btn btn-primary" [disabled]="verifyForm.invalid || saving()">Submit Verification</button>
            </div>
          </form>
        }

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
                <input formControlName="paymentReference" placeholder="e.g. NEFT-ADM-001" />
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
            <option value="BUDGET_VERIFIED">BUDGET_VERIFIED</option>
            <option value="BUDGET_EXCEEDED">BUDGET_EXCEEDED</option>
            <option value="DEPT_HEAD_APPROVED">DEPT_HEAD_APPROVED</option>
            <option value="FINANCE_APPROVED">FINANCE_APPROVED</option>
            <option value="EXECUTED">EXECUTED</option>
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
              <th>Title</th>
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
              <tr><td colspan="8" class="empty-state">Loading expenses...</td></tr>
            } @else if (expenses().length === 0) {
              <tr><td colspan="8" class="empty-state">No admin expenses found.</td></tr>
            } @else {
              @for (e of expenses(); track e.id) {
                <tr>
                  <td class="mono">{{ e.expenseCode }}</td>
                  <td>{{ e.title }}<div class="stat-sub">{{ e.purpose }}</div></td>
                  <td>{{ e.category }}</td>
                  <td>{{ e.requestedBy }}</td>
                  <td class="text-right">{{ e.amount | currency:'INR' }}</td>
                  <td>{{ e.expenseDate }}</td>
                  <td><span [class]="badge(e.status)">{{ e.status }}</span></td>
                  <td>
                    <div class="actions-cell">
                      @if (e.status === 'INITIATED' || e.status === 'BUDGET_EXCEEDED') {
                        <button type="button" class="btn btn-secondary btn-sm" (click)="verifyBudget(e)">Verify Budget</button>
                      }
                      @if (e.status === 'BUDGET_VERIFIED' || e.status === 'DEPT_HEAD_APPROVED') {
                        <button type="button" class="btn btn-success btn-sm" (click)="openAction(e, 'approve')">Approve / Reject</button>
                      }
                      @if ((e.status === 'DEPT_HEAD_APPROVED' && e.amount <= 50000) || e.status === 'FINANCE_APPROVED') {
                        <button type="button" class="btn btn-secondary btn-sm" (click)="openAction(e, 'execute')">Execute</button>
                      }
                      @if (e.status === 'EXECUTED') {
                        <button type="button" class="btn btn-secondary btn-sm" (click)="openAction(e, 'verify-finance')">Finance Verify</button>
                      }
                      @if (e.status === 'FINANCE_VERIFIED') {
                        <button type="button" class="btn btn-primary btn-sm" (click)="openAction(e, 'pay')">Pay</button>
                      }
                      @if (e.status === 'INITIATED' || e.status === 'BUDGET_EXCEEDED' || e.status === 'REJECTED') {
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
export class AdminExpensesComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notify = inject(NotificationService);
  private readonly fb = inject(FormBuilder);

  readonly today = new Date().toISOString().slice(0, 10);
  readonly badge = statusBadgeClass;

  readonly expenses = signal<AdminExpense[]>([]);
  readonly categories = signal<CategoryInfo[]>([]);
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly showForm = signal(false);
  readonly activeExpense = signal<AdminExpense | null>(null);
  readonly activeAction = signal<AdminAction | null>(null);

  readonly form = this.fb.nonNullable.group({
    title: ['', Validators.required],
    purpose: ['', Validators.required],
    category: ['', Validators.required],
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

  readonly approveForm = this.fb.nonNullable.group({
    approverName: ['', Validators.required],
    role: ['DEPARTMENT_HEAD', Validators.required],
    approved: [true, Validators.required],
    remarks: ['']
  });

  readonly executeForm = this.fb.nonNullable.group({
    executionNotes: ['', Validators.required]
  });

  readonly verifyForm = this.fb.nonNullable.group({
    verifiedBy: ['', Validators.required],
    verified: [true, Validators.required],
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
    this.api.getAdminCategories().subscribe({
      next: data => this.categories.set(data),
      error: err => this.notify.showError(extractErrorMessage(err))
    });
    this.loadExpenses();
  }

  loadExpenses(): void {
    this.loading.set(true);
    this.api.getAdminExpenses(this.filterForm.getRawValue()).subscribe({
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
    this.form.reset({ title: '', purpose: '', category: '', amount: 0, expenseDate: this.today, requestedBy: '' });
  }

  resetFilters(): void {
    this.filterForm.reset({ status: '', category: '', year: '', month: '' });
    this.loadExpenses();
  }

  createExpense(): void {
    if (this.form.invalid) return;
    this.saving.set(true);
    this.api.createAdminExpense(this.form.getRawValue()).subscribe({
      next: res => {
        this.saving.set(false);
        this.showForm.set(false);
        this.resetCreateForm();
        this.notify.showSuccess(`Expense ${res.expenseCode} initiated.`);
        this.loadExpenses();
      },
      error: err => {
        this.saving.set(false);
        this.notify.showError(extractErrorMessage(err));
      }
    });
  }

  verifyBudget(exp: AdminExpense): void {
    if (!exp.id) return;
    this.api.verifyAdminBudget(exp.id).subscribe({
      next: updated => {
        this.notify.showSuccess(`Budget check result for ${updated.expenseCode}: ${updated.status}.`);
        this.loadExpenses();
      },
      error: err => this.notify.showError(extractErrorMessage(err))
    });
  }

  openAction(exp: AdminExpense, action: AdminAction): void {
    this.activeExpense.set(exp);
    this.activeAction.set(action);
    const defaultRole = exp.status === 'DEPT_HEAD_APPROVED' ? 'FINANCE_MANAGER' : 'DEPARTMENT_HEAD';
    this.approveForm.reset({ approverName: '', role: defaultRole, approved: true, remarks: '' });
    this.executeForm.reset({ executionNotes: '' });
    this.verifyForm.reset({ verifiedBy: '', verified: true, remarks: '' });
    this.payForm.reset({ paymentMode: 'BANK', paymentReference: '', paymentDate: this.today, paidBy: '', remarks: '' });
  }

  closeAction(): void {
    this.activeExpense.set(null);
    this.activeAction.set(null);
  }

  submitApprove(): void {
    const exp = this.activeExpense();
    if (!exp?.id || this.approveForm.invalid) return;
    this.saving.set(true);
    this.api.approveAdminExpense(exp.id, this.approveForm.getRawValue()).subscribe({
      next: updated => {
        this.saving.set(false);
        this.closeAction();
        this.notify.showSuccess(`Expense ${updated.expenseCode} updated to ${updated.status}.`);
        this.loadExpenses();
      },
      error: err => {
        this.saving.set(false);
        this.notify.showError(extractErrorMessage(err));
      }
    });
  }

  submitExecute(): void {
    const exp = this.activeExpense();
    if (!exp?.id || this.executeForm.invalid) return;
    this.saving.set(true);
    this.api.executeAdminExpense(exp.id, this.executeForm.getRawValue()).subscribe({
      next: updated => {
        this.saving.set(false);
        this.closeAction();
        this.notify.showSuccess(`Expense ${updated.expenseCode} marked as EXECUTED.`);
        this.loadExpenses();
      },
      error: err => {
        this.saving.set(false);
        this.notify.showError(extractErrorMessage(err));
      }
    });
  }

  submitVerifyFinance(): void {
    const exp = this.activeExpense();
    if (!exp?.id || this.verifyForm.invalid) return;
    this.saving.set(true);
    this.api.verifyAdminFinance(exp.id, this.verifyForm.getRawValue()).subscribe({
      next: updated => {
        this.saving.set(false);
        this.closeAction();
        this.notify.showSuccess(`Finance verification saved (${updated.status}).`);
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
    this.api.payAdminExpense(exp.id, this.payForm.getRawValue()).subscribe({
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

  deleteExpense(exp: AdminExpense): void {
    if (!exp.id || !confirm(`Delete expense ${exp.expenseCode}?`)) return;
    this.api.deleteAdminExpense(exp.id).subscribe({
      next: msg => {
        this.notify.showSuccess(msg || 'Expense deleted.');
        this.loadExpenses();
      },
      error: err => this.notify.showError(extractErrorMessage(err))
    });
  }
}
