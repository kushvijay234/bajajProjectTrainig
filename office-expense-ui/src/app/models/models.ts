export interface CategoryInfo {
  code: string;
  displayName: string;
  responsibleDepartment: string;
  examples: string;
}

export interface PaymentInfo {
  id?: number;
  paymentReference: string;
  paymentMode: string;
  paidAmount?: number;
  paymentDate: string;
  paidBy: string;
  remarks?: string;
}

export interface EmployeeClaim {
  id?: number;
  claimCode?: string;
  employeeId: string;
  employeeName: string;
  departmentName?: string;
  category: string;
  title: string;
  businessPurpose: string;
  amount: number;
  expenseDate: string;
  status?: string;
  managerVerifiedBy?: string;
  managerRemarks?: string;
  hrApprovedBy?: string;
  hrApprovedAt?: string;
  hrRemarks?: string;
  adminApprovedBy?: string;
  adminApprovedAt?: string;
  adminRemarks?: string;
  financeVerifiedBy?: string;
  financeRemarks?: string;
  approvedBy?: string;
  approvalRemarks?: string;
  rejectionReason?: string;
  payment?: PaymentInfo;
}

export interface HrExpense {
  id?: number;
  expenseCode?: string;
  title: string;
  purpose: string;
  category: string;
  departmentName?: string;
  eventOrProgramName?: string;
  employeeCount?: number | null;
  amount: number;
  expenseDate: string;
  requestedBy: string;
  status?: string;
  hrHeadApprovedBy?: string;
  approvalRemarks?: string;
  financeVerifiedBy?: string;
  financeRemarks?: string;
  rejectionReason?: string;
  payment?: PaymentInfo;
}

export interface AdminExpense {
  id?: number;
  expenseCode?: string;
  title: string;
  purpose: string;
  category: string;
  departmentName?: string;
  amount: number;
  expenseDate: string;
  requestedBy: string;
  status?: string;
  budgetVerified?: boolean;
  deptHeadApprovedBy?: string;
  financeApprovedBy?: string;
  approvalRemarks?: string;
  rejectionReason?: string;
  executionNotes?: string;
  financeVerifiedBy?: string;
  financeVerificationRemarks?: string;
  payment?: PaymentInfo;
}

export interface AdminBudget {
  id?: number;
  departmentName?: string;
  budgetYear: number;
  allocatedAmount: number;
  reservedAmount?: number;
  spentAmount?: number;
  availableAmount?: number;
  utilizationPercent?: number;
  notes?: string;
}

export interface LedgerEntry {
  id: number;
  expenseId: number;
  expenseCode: string;
  entryDate: string;
  entryType: string;
  departmentName: string;
  category: string;
  debitAmount: number;
  creditAmount: number;
  description: string;
  referenceNumber: string;
}

export interface FinanceBill {
  id?: number;
  billCode?: string;
  sourceDepartment: string;
  sourceReferenceCode?: string;
  sourceExpenseId?: number;
  title: string;
  description: string;
  category: string;
  submittedBy: string;
  amount: number;
  billDate: string;
  invoiceNumber?: string;
  invoiceDate?: string;
  invoiceAmount?: number | null;
  status?: string;
  financeHeadName?: string;
  approvalRemarks?: string;
  rejectionReason?: string;
  paymentMode?: string;
  paymentReference?: string;
  paymentDate?: string;
  paidBy?: string;
}

export interface FinanceBudget {
  id?: number;
  department: string;
  budgetYear: number;
  allocatedAmount: number;
  spentAmount?: number;
  availableAmount?: number;
  utilizationPercent?: number;
  notes?: string;
}

export interface AuditLog {
  id: number;
  billId: number;
  billCode: string;
  action: string;
  actionBy: string;
  sourceDepartment: string;
  amount: number;
  remarks: string;
  actionAt: string;
}

export function statusBadgeClass(status?: string): string {
  switch (status) {
    case 'PAID':
    case 'APPROVED':
    case 'FINANCE_APPROVED':
      return 'badge badge-paid';
    case 'REJECTED':
    case 'BUDGET_EXCEEDED':
      return 'badge badge-rejected';
    case 'MANAGER_VERIFIED':
    case 'HR_APPROVED':
    case 'ADMIN_APPROVED':
    case 'HR_ADMIN_APPROVED':
    case 'FINANCE_VERIFIED':
    case 'BUDGET_VERIFIED':
    case 'DEPT_HEAD_APPROVED':
    case 'HR_HEAD_APPROVED':
    case 'EXECUTED':
      return 'badge badge-verified';
    default:
      return 'badge badge-pending';
  }
}

export function extractErrorMessage(err: any): string {
  if (err?.error?.message) return err.error.message;
  if (err?.error?.error) return err.error.error;
  if (typeof err?.error === 'string' && err.error.length < 300) return err.error;
  if (err?.status === 0) return 'Could not reach the microservice. Check that the backend service is running.';
  return err?.message || 'Request failed';
}
