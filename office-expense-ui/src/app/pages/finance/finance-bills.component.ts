import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService, NotificationService } from '../../services/api.service';
import { AuditLog, FinanceBill, extractErrorMessage, statusBadgeClass } from '../../models/models';

type BillAction = 'approve' | 'reject' | 'pay' | 'logs' | 'bulk';

const ALL_CATEGORIES = [
  'OFFICE_RENT', 'UTILITIES', 'STATIONERY', 'MAINTENANCE',
  'IT_EXPENSES', 'HOUSEKEEPING', 'SECURITY', 'ADMINISTRATIVE',
  'TRAVEL', 'EMPLOYEE_EXPENSES',
  'RECRUITMENT', 'TRAINING_DEVELOPMENT', 'EMPLOYEE_WELFARE',
  'EMPLOYEE_ONBOARDING', 'PAYROLL_ADMINISTRATION',
  'MISCELLANEOUS'
];

@Component({
  selector: 'app-finance-bills',
  imports: [ReactiveFormsModule, CurrencyPipe],
  template: `
    <div class="page-header">
      <div>
        <h1>Finance Head — Bills &amp; Approvals</h1>
        <p class="page-subtitle">Submit, filter, approve, reject, bulk-approve, pay, and inspect audit logs for bills across all modules.</p>
      </div>
      <div class="actions-cell">
        @if (selectedIds().length > 0) {
          <button type="button" class="btn btn-success" (click)="openBulkApprove()">
            Bulk Approve ({{ selectedIds().length }})
          </button>
        }
        <button type="button" class="btn btn-primary" (click)="showForm.set(!showForm())">
          {{ showForm() ? 'Close Form' : '+ Submit Bill' }}
        </button>
      </div>
    </div>

    <div class="tabs">
      <button type="button" class="tab-btn" [class.active]="viewMode() === 'all'" (click)="setView('all')">All Bills</button>
      <button type="button" class="tab-btn" [class.active]="viewMode() === 'pending'" (click)="setView('pending')">Pending Approval</button>
    </div>

    @if (showForm()) {
      <div class="card">
        <h2 class="card-title">Submit Bill to Finance Head</h2>
        <form [formGroup]="billForm" (ngSubmit)="submitBill()">
          <div class="form-grid">
            <div class="form-group">
              <label>Source Department *</label>
              <select formControlName="sourceDepartment">
                <option value="EMPLOYEE">EMPLOYEE</option>
                <option value="HR">HR</option>
                <option value="ADMIN">ADMIN</option>
              </select>
            </div>
            <div class="form-group">
              <label>Source Reference Code</label>
              <input formControlName="sourceReferenceCode" placeholder="e.g. HR-2026-REC05" />
            </div>
            <div class="form-group">
              <label>Category *</label>
              <select formControlName="category">
                <option value="">Select category</option>
                @for (cat of categories; track cat) {
                  <option [value]="cat">{{ cat }}</option>
                }
              </select>
            </div>
            <div class="form-group">
              <label>Submitted By *</label>
              <input formControlName="submittedBy" placeholder="Requester name" />
            </div>
            <div class="form-group">
              <label>Title *</label>
              <input formControlName="title" placeholder="Bill title" />
            </div>
            <div class="form-group">
              <label>Amount (INR) *</label>
              <input type="number" step="0.01" formControlName="amount" />
            </div>
            <div class="form-group">
              <label>Bill Date *</label>
              <input type="date" formControlName="billDate" />
            </div>
            <div class="form-group">
              <label>Invoice Number</label>
              <input formControlName="invoiceNumber" placeholder="Optional" />
            </div>
            <div class="form-group">
              <label>Invoice Date</label>
              <input type="date" formControlName="invoiceDate" />
            </div>
            <div class="form-group">
              <label>Invoice Amount</label>
              <input type="number" step="0.01" formControlName="invoiceAmount" placeholder="Optional" />
            </div>
            <div class="form-group full">
              <label>Description *</label>
              <textarea formControlName="description" placeholder="Bill details"></textarea>
            </div>
          </div>
          <div class="form-actions">
            <button type="submit" class="btn btn-primary" [disabled]="billForm.invalid || saving()">
              {{ saving() ? 'Submitting...' : 'Submit Bill' }}
            </button>
            <button type="button" class="btn btn-secondary" (click)="resetBillForm()">Reset</button>
          </div>
        </form>
      </div>
    }

    @if (activeAction(); as act) {
      <div class="action-panel">
        <h2 class="card-title">
          <span>
            @switch (act) {
              @case ('approve') { Approve Bill — {{ activeBill()?.billCode }} }
              @case ('reject') { Reject Bill — {{ activeBill()?.billCode }} }
              @case ('bulk') { Bulk Approve {{ selectedIds().length }} Bill(s) }
              @case ('pay') { Record Payment — {{ activeBill()?.billCode }} ({{ activeBill()?.amount | currency:'INR' }}) }
              @case ('logs') { Audit Logs — {{ activeBill()?.billCode }} }
            }
          </span>
          <button type="button" class="btn btn-secondary btn-sm" (click)="closeAction()">Close</button>
        </h2>

        @if (act === 'approve' || act === 'reject' || act === 'bulk') {
          <form [formGroup]="decisionForm" (ngSubmit)="submitDecision()">
            <div class="form-grid">
              <div class="form-group">
                <label>Finance Head Name *</label>
                <input formControlName="financeHeadName" placeholder="e.g. Sandeep Kulkarni" />
              </div>
              <div class="form-group full">
                <label>Remarks {{ act === 'reject' ? '(Reason)' : '' }}</label>
                <input formControlName="remarks" placeholder="Enter remarks" />
              </div>
            </div>
            <div class="form-actions">
              <button type="submit" [class]="act === 'reject' ? 'btn btn-danger' : 'btn btn-primary'" [disabled]="decisionForm.invalid || saving()">
                {{ act === 'reject' ? 'Confirm Reject' : 'Confirm Approve' }}
              </button>
            </div>
          </form>
        }

        @if (act === 'pay') {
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
                <input formControlName="paymentReference" placeholder="e.g. NEFT-FIN-001" />
              </div>
              <div class="form-group">
                <label>Payment Date *</label>
                <input type="date" formControlName="paymentDate" />
              </div>
              <div class="form-group">
                <label>Paid By *</label>
                <input formControlName="paidBy" placeholder="e.g. Sandeep Kulkarni" />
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

        @if (act === 'logs') {
          <div class="table-wrap">
            <table>
              <thead>
                <tr><th>Action</th><th>Action By</th><th>Amount</th><th>Remarks</th><th>Time</th></tr>
              </thead>
              <tbody>
                @for (l of billLogs(); track l.id) {
                  <tr>
                    <td><span class="badge badge-verified">{{ l.action }}</span></td>
                    <td>{{ l.actionBy }}</td>
                    <td>{{ l.amount | currency:'INR' }}</td>
                    <td>{{ l.remarks || '-' }}</td>
                    <td>{{ l.actionAt }}</td>
                  </tr>
                } @empty {
                  <tr><td colspan="5" class="empty-state">No audit logs found.</td></tr>
                }
              </tbody>
            </table>
          </div>
        }
      </div>
    }

    <div class="card">
      @if (viewMode() === 'all') {
        <form [formGroup]="filterForm" (ngSubmit)="loadBills()" class="filter-bar">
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
            <label>Status</label>
            <select formControlName="status">
              <option value="">All</option>
              <option value="PENDING_APPROVAL">PENDING_APPROVAL</option>
              <option value="APPROVED">APPROVED</option>
              <option value="REJECTED">REJECTED</option>
              <option value="PAID">PAID</option>
            </select>
          </div>
          <div class="form-group">
            <label>Category</label>
            <select formControlName="category">
              <option value="">All</option>
              @for (cat of categories; track cat) {
                <option [value]="cat">{{ cat }}</option>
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
      }

      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th style="width:32px"></th>
              <th>Bill Code</th>
              <th>Dept</th>
              <th>Title</th>
              <th>Category</th>
              <th class="text-right">Amount</th>
              <th>Date</th>
              <th>Status</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            @if (loading()) {
              <tr><td colspan="9" class="empty-state">Loading bills...</td></tr>
            } @else if (bills().length === 0) {
              <tr><td colspan="9" class="empty-state">No bills found.</td></tr>
            } @else {
              @for (b of bills(); track b.id) {
                <tr>
                  <td>
                    @if (b.status === 'PENDING_APPROVAL' && b.id) {
                      <input type="checkbox" [checked]="isSelected(b.id)" (change)="toggleSelect(b.id)" />
                    }
                  </td>
                  <td class="mono">{{ b.billCode }}@if (b.sourceReferenceCode) {<div class="stat-sub">{{ b.sourceReferenceCode }}</div>}</td>
                  <td><strong>{{ b.sourceDepartment }}</strong></td>
                  <td>{{ b.title }}<div class="stat-sub">By {{ b.submittedBy }}</div></td>
                  <td>{{ b.category }}</td>
                  <td class="text-right">{{ b.amount | currency:'INR' }}</td>
                  <td>{{ b.billDate }}</td>
                  <td><span [class]="badge(b.status)">{{ b.status }}</span></td>
                  <td>
                    <div class="actions-cell">
                      @if (b.status === 'PENDING_APPROVAL') {
                        <button type="button" class="btn btn-success btn-sm" (click)="openBillAction(b, 'approve')">Approve</button>
                        <button type="button" class="btn btn-danger btn-sm" (click)="openBillAction(b, 'reject')">Reject</button>
                      }
                      @if (b.status === 'APPROVED') {
                        <button type="button" class="btn btn-primary btn-sm" (click)="openBillAction(b, 'pay')">Pay</button>
                      }
                      <button type="button" class="btn btn-secondary btn-sm" (click)="openLogs(b)">Logs</button>
                      @if (b.status === 'PENDING_APPROVAL' || b.status === 'REJECTED') {
                        <button type="button" class="btn btn-danger btn-sm" (click)="deleteBill(b)">Delete</button>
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
export class FinanceBillsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notify = inject(NotificationService);
  private readonly fb = inject(FormBuilder);

  readonly today = new Date().toISOString().slice(0, 10);
  readonly categories = ALL_CATEGORIES;
  readonly badge = statusBadgeClass;

  readonly bills = signal<FinanceBill[]>([]);
  readonly billLogs = signal<AuditLog[]>([]);
  readonly viewMode = signal<'all' | 'pending'>('all');
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly showForm = signal(false);
  readonly activeBill = signal<FinanceBill | null>(null);
  readonly activeAction = signal<BillAction | null>(null);
  readonly selectedMap = signal<Record<number, boolean>>({});
  readonly selectedIds = computed(() =>
    Object.entries(this.selectedMap()).filter(([, v]) => v).map(([k]) => Number(k))
  );

  readonly billForm = this.fb.nonNullable.group({
    sourceDepartment: ['ADMIN', Validators.required],
    sourceReferenceCode: [''],
    title: ['', Validators.required],
    description: ['', Validators.required],
    category: ['', Validators.required],
    submittedBy: ['', Validators.required],
    amount: [0, [Validators.required, Validators.min(0.01)]],
    billDate: [this.today, Validators.required],
    invoiceNumber: [''],
    invoiceDate: [''],
    invoiceAmount: [null as number | null]
  });

  readonly filterForm = this.fb.nonNullable.group({
    department: [''],
    status: [''],
    category: [''],
    year: [''],
    month: ['']
  });

  readonly decisionForm = this.fb.nonNullable.group({
    financeHeadName: ['', Validators.required],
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
    this.loadBills();
  }

  setView(mode: 'all' | 'pending'): void {
    this.viewMode.set(mode);
    this.selectedMap.set({});
    this.loadBills();
  }

  loadBills(): void {
    this.loading.set(true);
    const obs = this.viewMode() === 'pending'
      ? this.api.getPendingFinanceBills()
      : this.api.getFinanceBills(this.filterForm.getRawValue());
    obs.subscribe({
      next: data => {
        this.bills.set(data);
        this.loading.set(false);
      },
      error: err => {
        this.notify.showError(extractErrorMessage(err));
        this.loading.set(false);
      }
    });
  }

  resetBillForm(): void {
    this.billForm.reset({
      sourceDepartment: 'ADMIN', sourceReferenceCode: '', title: '', description: '',
      category: '', submittedBy: '', amount: 0, billDate: this.today,
      invoiceNumber: '', invoiceDate: '', invoiceAmount: null
    });
  }

  resetFilters(): void {
    this.filterForm.reset({ department: '', status: '', category: '', year: '', month: '' });
    this.loadBills();
  }

  submitBill(): void {
    if (this.billForm.invalid) return;
    this.saving.set(true);
    const raw = this.billForm.getRawValue();
    const payload: FinanceBill = {
      ...raw,
      sourceReferenceCode: raw.sourceReferenceCode || undefined,
      invoiceNumber: raw.invoiceNumber || undefined,
      invoiceDate: raw.invoiceDate || undefined,
      invoiceAmount: raw.invoiceAmount || undefined
    };
    this.api.submitFinanceBill(payload).subscribe({
      next: res => {
        this.saving.set(false);
        this.showForm.set(false);
        this.resetBillForm();
        this.notify.showSuccess(`Bill ${res.billCode} submitted.`);
        this.loadBills();
      },
      error: err => {
        this.saving.set(false);
        this.notify.showError(extractErrorMessage(err));
      }
    });
  }

  isSelected(id: number): boolean {
    return !!this.selectedMap()[id];
  }

  toggleSelect(id: number): void {
    this.selectedMap.update(curr => ({ ...curr, [id]: !curr[id] }));
  }

  openBulkApprove(): void {
    this.activeBill.set(null);
    this.activeAction.set('bulk');
    this.decisionForm.reset({ financeHeadName: '', remarks: '' });
  }

  openBillAction(bill: FinanceBill, action: BillAction): void {
    this.activeBill.set(bill);
    this.activeAction.set(action);
    this.decisionForm.reset({ financeHeadName: '', remarks: '' });
    this.payForm.reset({ paymentMode: 'BANK', paymentReference: '', paymentDate: this.today, paidBy: '', remarks: '' });
  }

  openLogs(bill: FinanceBill): void {
    if (!bill.id) return;
    this.activeBill.set(bill);
    this.activeAction.set('logs');
    this.billLogs.set([]);
    this.api.getFinanceBillAuditLogs(bill.id).subscribe({
      next: logs => this.billLogs.set(logs),
      error: err => this.notify.showError(extractErrorMessage(err))
    });
  }

  closeAction(): void {
    this.activeBill.set(null);
    this.activeAction.set(null);
  }

  submitDecision(): void {
    const act = this.activeAction();
    if (!act || this.decisionForm.invalid) return;
    const body = this.decisionForm.getRawValue();
    this.saving.set(true);

    if (act === 'bulk') {
      this.api.bulkApproveFinanceBills({ billIds: this.selectedIds(), ...body }).subscribe({
        next: list => {
          this.saving.set(false);
          this.selectedMap.set({});
          this.closeAction();
          this.notify.showSuccess(`Approved ${list.length} bill(s).`);
          this.loadBills();
        },
        error: err => {
          this.saving.set(false);
          this.notify.showError(extractErrorMessage(err));
        }
      });
      return;
    }

    const bill = this.activeBill();
    if (!bill?.id) return;
    const obs = act === 'approve'
      ? this.api.approveFinanceBill(bill.id, body)
      : this.api.rejectFinanceBill(bill.id, body);
    obs.subscribe({
      next: updated => {
        this.saving.set(false);
        this.closeAction();
        this.notify.showSuccess(`Bill ${updated.billCode} updated to ${updated.status}.`);
        this.loadBills();
      },
      error: err => {
        this.saving.set(false);
        this.notify.showError(extractErrorMessage(err));
      }
    });
  }

  submitPayment(): void {
    const bill = this.activeBill();
    if (!bill?.id || this.payForm.invalid) return;
    this.saving.set(true);
    this.api.payFinanceBill(bill.id, this.payForm.getRawValue()).subscribe({
      next: updated => {
        this.saving.set(false);
        this.closeAction();
        this.notify.showSuccess(`Payment recorded for ${updated.billCode}.`);
        this.loadBills();
      },
      error: err => {
        this.saving.set(false);
        this.notify.showError(extractErrorMessage(err));
      }
    });
  }

  deleteBill(bill: FinanceBill): void {
    if (!bill.id || !confirm(`Delete bill ${bill.billCode}?`)) return;
    this.api.deleteFinanceBill(bill.id).subscribe({
      next: msg => {
        this.notify.showSuccess(msg || 'Bill deleted.');
        this.loadBills();
      },
      error: err => this.notify.showError(extractErrorMessage(err))
    });
  }
}
