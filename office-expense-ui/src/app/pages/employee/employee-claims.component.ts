import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService, NotificationService } from '../../services/api.service';
import { AuthService } from '../../services/auth.service';
import { CategoryInfo, EmployeeClaim, extractErrorMessage, statusBadgeClass } from '../../models/models';

type ClaimAction = 'approve-hr' | 'approve-admin' | 'approve' | 'pay';

@Component({
  selector: 'app-employee-claims',
  imports: [ReactiveFormsModule, CurrencyPipe],
  template: `
    <div class="page-header">
      <div>
        <h1>{{ pageTitle() }}</h1>
        <p class="page-subtitle">{{ pageSubtitle() }}</p>
      </div>
      @if (isEmployee()) {
        <button type="button" class="btn btn-primary" (click)="toggleForm()">
          {{ showForm() ? 'Close Form' : '+ Apply Claim' }}
        </button>
      }
    </div>

    @if (isEmployee() && showForm()) {
      <div class="card">
        <h2 class="card-title">Apply for Expense Claim</h2>
        <form [formGroup]="claimForm" (ngSubmit)="submitClaim()">
          <div class="form-grid">
            <div class="form-group">
              <label>Employee ID</label>
              <input formControlName="employeeId" readonly />
            </div>
            <div class="form-group">
              <label>Employee Name</label>
              <input formControlName="employeeName" readonly />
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
              <input type="number" step="0.01" formControlName="amount" placeholder="0.00" />
            </div>
            <div class="form-group">
              <label>Expense Date *</label>
              <input type="date" formControlName="expenseDate" />
            </div>
            <div class="form-group">
              <label>Title *</label>
              <input formControlName="title" placeholder="Short title" />
            </div>
            <div class="form-group full">
              <label>Business Purpose *</label>
              <textarea formControlName="businessPurpose" placeholder="Explain the official purpose"></textarea>
            </div>
          </div>
          <div class="form-actions">
            <button type="submit" class="btn btn-primary" [disabled]="claimForm.invalid || saving()">
              {{ saving() ? 'Submitting...' : 'Submit Claim' }}
            </button>
            <button type="button" class="btn btn-secondary" (click)="resetClaimForm()">Reset</button>
          </div>
        </form>
      </div>
    }

    @if (activeClaim(); as claim) {
      <div class="action-panel">
        <h2 class="card-title">
          <span>
            @switch (activeAction()) {
              @case ('approve-hr') { HR Approval — {{ claim.claimCode }} ({{ claim.employeeName }}) }
              @case ('approve-admin') { Admin Approval — {{ claim.claimCode }} ({{ claim.employeeName }}) }
              @case ('approve') { Finance Head Approval — {{ claim.claimCode }} ({{ claim.amount | currency:'INR' }}) }
              @case ('pay') { Pass Fund / Record Payment — {{ claim.claimCode }} ({{ claim.amount | currency:'INR' }}) }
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
                <input formControlName="paymentReference" placeholder="e.g. NEFT-EMP-001" />
              </div>
              <div class="form-group">
                <label>Payment Date *</label>
                <input type="date" formControlName="paymentDate" />
              </div>
              <div class="form-group">
                <label>Paid By *</label>
                <input formControlName="paidBy" placeholder="Finance Head name" />
              </div>
              <div class="form-group full">
                <label>Remarks</label>
                <input formControlName="remarks" placeholder="Optional note" />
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
                <label>Approved By *</label>
                <input formControlName="actorName" placeholder="Full name" />
              </div>
              <div class="form-group">
                <label>Decision *</label>
                <select formControlName="decision">
                  <option [ngValue]="true">Approve</option>
                  <option [ngValue]="false">Reject</option>
                </select>
              </div>
              <div class="form-group full">
                <label>Remarks</label>
                <input formControlName="remarks" placeholder="Approval or rejection note" />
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
      <form [formGroup]="filterForm" (ngSubmit)="loadClaims()" class="filter-bar">
        @if (!isEmployee()) {
          <div class="form-group">
            <label>Employee ID</label>
            <input formControlName="employeeId" placeholder="All employees" />
          </div>
        }
        <div class="form-group">
          <label>Status</label>
          <select formControlName="status">
            <option value="">All</option>
            <option value="SUBMITTED">SUBMITTED</option>
            <option value="HR_APPROVED">HR_APPROVED</option>
            <option value="ADMIN_APPROVED">ADMIN_APPROVED</option>
            <option value="HR_ADMIN_APPROVED">HR_ADMIN_APPROVED</option>
            <option value="FINANCE_VERIFIED">FINANCE_VERIFIED</option>
            <option value="APPROVED">APPROVED</option>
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
              @if (!isEmployee()) {
                <th>Employee</th>
              }
              <th>Category</th>
              <th>Title</th>
              <th class="text-right">Amount</th>
              <th>Date</th>
              <th>Approvals</th>
              <th>Status</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            @if (loading()) {
              <tr><td [attr.colspan]="isEmployee() ? 8 : 9" class="empty-state">Loading claims...</td></tr>
            } @else if (claims().length === 0) {
              <tr><td [attr.colspan]="isEmployee() ? 8 : 9" class="empty-state">No employee claims found.</td></tr>
            } @else {
              @for (c of claims(); track c.id) {
                <tr>
                  <td class="mono">{{ c.claimCode }}</td>
                  @if (!isEmployee()) {
                    <td>{{ c.employeeName }}<div class="stat-sub">{{ c.employeeId }}</div></td>
                  }
                  <td>{{ c.category }}</td>
                  <td>{{ c.title }}<div class="stat-sub">{{ c.businessPurpose }}</div></td>
                  <td class="text-right">{{ c.amount | currency:'INR' }}</td>
                  <td>{{ c.expenseDate }}</td>
                  <td style="font-size: 12px; white-space: nowrap;">
                    <div>HR: <strong>{{ c.hrApprovedBy ? c.hrApprovedBy : 'Pending' }}</strong></div>
                    <div>Admin: <strong>{{ c.adminApprovedBy ? c.adminApprovedBy : 'Pending' }}</strong></div>
                    <div>Finance: <strong>{{ c.approvedBy ? c.approvedBy : 'Pending' }}</strong></div>
                  </td>
                  <td>
                    <span [class]="badge(c.status)">{{ c.status }}</span>
                    @if (c.rejectionReason) {
                      <div class="stat-sub">{{ c.rejectionReason }}</div>
                    }
                  </td>
                  <td>
                    <div class="actions-cell">
                      @if (canHrApprove(c)) {
                        <button type="button" class="btn btn-success btn-sm" (click)="openAction(c, 'approve-hr')">HR Approve / Reject</button>
                      }
                      @if (canAdminApprove(c)) {
                        <button type="button" class="btn btn-success btn-sm" (click)="openAction(c, 'approve-admin')">Admin Approve / Reject</button>
                      }
                      @if (canFinanceApprove(c)) {
                        <button type="button" class="btn btn-success btn-sm" (click)="openAction(c, 'approve')">Approve / Reject</button>
                      }
                      @if (canFinancePay(c)) {
                        <button type="button" class="btn btn-primary btn-sm" (click)="openAction(c, 'pay')">Pass Fund / Pay</button>
                      }
                      @if (canDelete(c)) {
                        <button type="button" class="btn btn-danger btn-sm" (click)="deleteClaim(c)">Delete</button>
                      }
                      @if (isFinanceHead() && !canFinanceApprove(c) && !canFinancePay(c) && (c.status === 'SUBMITTED' || c.status === 'HR_APPROVED' || c.status === 'ADMIN_APPROVED' || c.status === 'MANAGER_VERIFIED')) {
                        <span class="stat-sub">Awaiting HR &amp; Admin</span>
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
export class EmployeeClaimsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notify = inject(NotificationService);
  private readonly fb = inject(FormBuilder);
  readonly auth = inject(AuthService);

  readonly today = new Date().toISOString().slice(0, 10);
  readonly badge = statusBadgeClass;

  readonly isEmployee = computed(() => this.auth.hasRole('EMPLOYEE'));
  readonly isHr = computed(() => this.auth.hasRole('HR'));
  readonly isAdmin = computed(() => this.auth.hasRole('ADMIN'));
  readonly isFinanceHead = computed(() => this.auth.hasRole('FINANCE_HEAD'));

  readonly pageTitle = computed(() => {
    if (this.isEmployee()) return 'My Expense Claims';
    if (this.isHr()) return 'Employee Claims — HR Approval';
    if (this.isAdmin()) return 'Employee Claims — Admin Approval';
    return 'Employee Claims — Finance Approval & Payout';
  });

  readonly pageSubtitle = computed(() => {
    if (this.isEmployee()) {
      const u = this.auth.user();
      return `${u?.employeeCode ?? ''} • ${u?.fullName ?? ''} — Apply for claims and track HR, Admin, and Finance Head approvals.`;
    }
    if (this.isHr()) return 'Review and approve or reject employee claims. Claims need both HR and Admin approval before Finance Head release.';
    if (this.isAdmin()) return 'Review and approve or reject employee claims. Claims need both HR and Admin approval before Finance Head release.';
    return 'Approve claims verified by both HR and Admin, then pass the fund / record payment.';
  });

  readonly claims = signal<EmployeeClaim[]>([]);
  readonly categories = signal<CategoryInfo[]>([]);
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly showForm = signal(false);
  readonly activeClaim = signal<EmployeeClaim | null>(null);
  readonly activeAction = signal<ClaimAction | null>(null);

  readonly claimForm = this.fb.nonNullable.group({
    employeeId: ['', Validators.required],
    employeeName: ['', Validators.required],
    category: ['', Validators.required],
    title: ['', Validators.required],
    businessPurpose: ['', Validators.required],
    amount: [0, [Validators.required, Validators.min(0.01)]],
    expenseDate: [this.today, Validators.required]
  });

  readonly filterForm = this.fb.nonNullable.group({
    employeeId: [''],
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
    this.resetClaimForm();
    this.api.getEmployeeCategories().subscribe({
      next: data => this.categories.set(data),
      error: err => this.notify.showError(extractErrorMessage(err))
    });
    this.loadClaims();
  }

  toggleForm(): void {
    const next = !this.showForm();
    this.showForm.set(next);
    if (next) {
      this.resetClaimForm();
    }
  }

  resetClaimForm(): void {
    const u = this.auth.user();
    this.claimForm.reset({
      employeeId: u?.employeeCode ?? '',
      employeeName: u?.fullName ?? '',
      category: '',
      title: '',
      businessPurpose: '',
      amount: 0,
      expenseDate: this.today
    });
  }

  canHrApprove(c: EmployeeClaim): boolean {
    if (!this.isHr()) return false;
    return !c.hrApprovedBy && (c.status === 'SUBMITTED' || c.status === 'ADMIN_APPROVED' || c.status === 'MANAGER_VERIFIED');
  }

  canAdminApprove(c: EmployeeClaim): boolean {
    if (!this.isAdmin()) return false;
    return !c.adminApprovedBy && (c.status === 'SUBMITTED' || c.status === 'HR_APPROVED' || c.status === 'MANAGER_VERIFIED');
  }

  canFinanceApprove(c: EmployeeClaim): boolean {
    if (!this.isFinanceHead()) return false;
    return c.status === 'HR_ADMIN_APPROVED' || c.status === 'FINANCE_VERIFIED';
  }

  canFinancePay(c: EmployeeClaim): boolean {
    return this.isFinanceHead() && c.status === 'APPROVED';
  }

  canDelete(c: EmployeeClaim): boolean {
    if (this.isEmployee()) return c.status === 'SUBMITTED' || c.status === 'REJECTED';
    if (this.isFinanceHead()) return c.status === 'REJECTED';
    return false;
  }

  loadClaims(): void {
    this.loading.set(true);
    const filters = this.filterForm.getRawValue();
    this.api.getEmployeeClaims(this.isEmployee() ? { ...filters, employeeId: '' } : filters).subscribe({
      next: data => {
        this.claims.set(data);
        this.loading.set(false);
      },
      error: err => {
        this.notify.showError(extractErrorMessage(err));
        this.loading.set(false);
      }
    });
  }

  resetFilters(): void {
    this.filterForm.reset({ employeeId: '', status: '', category: '', year: '', month: '' });
    this.loadClaims();
  }

  submitClaim(): void {
    if (this.claimForm.invalid) return;
    this.saving.set(true);
    this.api.submitEmployeeClaim(this.claimForm.getRawValue()).subscribe({
      next: res => {
        this.saving.set(false);
        this.showForm.set(false);
        this.resetClaimForm();
        this.notify.showSuccess(`Claim ${res.claimCode} submitted for HR & Admin approval.`);
        this.loadClaims();
      },
      error: err => {
        this.saving.set(false);
        this.notify.showError(extractErrorMessage(err));
      }
    });
  }

  openAction(claim: EmployeeClaim, action: ClaimAction): void {
    const actorName = this.auth.user()?.fullName ?? '';
    this.activeClaim.set(claim);
    this.activeAction.set(action);
    this.actionForm.reset({ actorName, decision: true, remarks: '' });
    this.payForm.reset({ paymentMode: 'BANK', paymentReference: '', paymentDate: this.today, paidBy: actorName, remarks: '' });
  }

  closeAction(): void {
    this.activeClaim.set(null);
    this.activeAction.set(null);
  }

  submitAction(): void {
    const claim = this.activeClaim();
    const action = this.activeAction();
    if (!claim?.id || !action || this.actionForm.invalid) return;
    const { actorName, decision, remarks } = this.actionForm.getRawValue();
    this.saving.set(true);

    const obs = action === 'approve-hr'
      ? this.api.approveEmployeeClaimByHr(claim.id, { approvedBy: actorName, approved: decision, remarks })
      : action === 'approve-admin'
        ? this.api.approveEmployeeClaimByAdmin(claim.id, { approvedBy: actorName, approved: decision, remarks })
        : this.api.approveEmployeeClaim(claim.id, { approvedBy: actorName, approved: decision, remarks });

    obs.subscribe({
      next: updated => {
        this.saving.set(false);
        this.closeAction();
        this.notify.showSuccess(`Claim ${updated.claimCode} updated to ${updated.status}.`);
        this.loadClaims();
      },
      error: err => {
        this.saving.set(false);
        this.notify.showError(extractErrorMessage(err));
      }
    });
  }

  submitPayment(): void {
    const claim = this.activeClaim();
    if (!claim?.id || this.payForm.invalid) return;
    this.saving.set(true);
    this.api.payEmployeeClaim(claim.id, this.payForm.getRawValue()).subscribe({
      next: updated => {
        this.saving.set(false);
        this.closeAction();
        this.notify.showSuccess(`Fund released & payment recorded for ${updated.claimCode}.`);
        this.loadClaims();
      },
      error: err => {
        this.saving.set(false);
        this.notify.showError(extractErrorMessage(err));
      }
    });
  }

  deleteClaim(claim: EmployeeClaim): void {
    if (!claim.id || !confirm(`Delete claim ${claim.claimCode}?`)) return;
    this.api.deleteEmployeeClaim(claim.id).subscribe({
      next: msg => {
        this.notify.showSuccess(msg || 'Claim deleted.');
        this.loadClaims();
      },
      error: err => this.notify.showError(extractErrorMessage(err))
    });
  }
}
