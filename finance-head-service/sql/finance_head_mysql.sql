

-- 1. Create Database
CREATE DATABASE IF NOT EXISTS finance_head_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE finance_head_db;

-- ============================================================================
-- 2. Table: department_budgets
--    Entity: com.bajaj.office.finance.entity.DepartmentBudget
-- ============================================================================
CREATE TABLE IF NOT EXISTS department_budgets (
    id               BIGINT         NOT NULL AUTO_INCREMENT,
    department       VARCHAR(20)    NOT NULL,
    budget_year      INT            NOT NULL,
    allocated_amount DECIMAL(15, 2) NOT NULL,
    spent_amount     DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    notes            VARCHAR(250)   NULL,
    updated_at       DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_department_budgets PRIMARY KEY (id),
    CONSTRAINT uk_department_budgets_dept_year UNIQUE (department, budget_year),
    CONSTRAINT chk_fh_budget_dept CHECK (department IN ('EMPLOYEE', 'HR', 'ADMIN')),
    CONSTRAINT chk_fh_budget_year CHECK (budget_year BETWEEN 2020 AND 2100),
    CONSTRAINT chk_fh_budget_amounts CHECK (allocated_amount > 0 AND spent_amount >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 3. Table: finance_bills
--    Entity: com.bajaj.office.finance.entity.FinanceBill
-- ============================================================================
CREATE TABLE IF NOT EXISTS finance_bills (
    id                    BIGINT         NOT NULL AUTO_INCREMENT,
    bill_code             VARCHAR(30)    NOT NULL,
    source_department     VARCHAR(20)    NOT NULL,
    source_reference_code VARCHAR(40)    NULL,
    source_expense_id     BIGINT         NULL,
    title                 VARCHAR(150)   NOT NULL,
    description           VARCHAR(500)   NOT NULL,
    category              VARCHAR(35)    NOT NULL,
    submitted_by          VARCHAR(100)   NOT NULL,
    amount                DECIMAL(15, 2) NOT NULL,
    bill_date             DATE           NOT NULL,
    invoice_number        VARCHAR(50)    NULL,
    invoice_date          DATE           NULL,
    invoice_amount        DECIMAL(15, 2) NULL,
    status                VARCHAR(25)    NOT NULL DEFAULT 'PENDING_APPROVAL',
    finance_head_name     VARCHAR(100)   NULL,
    approved_at           DATETIME(6)    NULL,
    approval_remarks      VARCHAR(250)   NULL,
    rejection_reason      VARCHAR(250)   NULL,
    payment_mode          VARCHAR(20)    NULL,
    payment_reference     VARCHAR(60)    NULL,
    payment_date          DATE           NULL,
    paid_by               VARCHAR(100)   NULL,
    created_at            DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at            DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_finance_bills PRIMARY KEY (id),
    CONSTRAINT uk_finance_bills_code UNIQUE (bill_code),
    CONSTRAINT uk_finance_bills_dept_ref UNIQUE (source_department, source_reference_code),
    CONSTRAINT uk_finance_bills_payment_ref UNIQUE (payment_reference),
    CONSTRAINT chk_bill_department CHECK (source_department IN ('EMPLOYEE', 'HR', 'ADMIN')),
    CONSTRAINT chk_bill_amount CHECK (amount > 0),
    CONSTRAINT chk_bill_status CHECK (status IN ('PENDING_APPROVAL', 'APPROVED', 'REJECTED', 'PAID')),
    CONSTRAINT chk_bill_payment_mode CHECK (
        payment_mode IS NULL OR payment_mode IN ('BANK', 'CASH', 'UPI', 'CHEQUE')
    ),
    CONSTRAINT chk_bill_category CHECK (
        category IN (
            'OFFICE_RENT', 'UTILITIES', 'STATIONERY', 'MAINTENANCE',
            'IT_EXPENSES', 'HOUSEKEEPING', 'SECURITY', 'ADMINISTRATIVE',
            'TRAVEL', 'EMPLOYEE_EXPENSES',
            'RECRUITMENT', 'TRAINING_DEVELOPMENT', 'EMPLOYEE_WELFARE',
            'EMPLOYEE_ONBOARDING', 'PAYROLL_ADMINISTRATION',
            'MISCELLANEOUS'
        )
    ),

    INDEX idx_finance_bills_department (source_department),
    INDEX idx_finance_bills_status (status),
    INDEX idx_finance_bills_category (category),
    INDEX idx_finance_bills_date (bill_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 4. Table: approval_audit_logs (Many-to-One with finance_bills)
--    Entity: com.bajaj.office.finance.entity.ApprovalAuditLog
-- ============================================================================
CREATE TABLE IF NOT EXISTS approval_audit_logs (
    id                BIGINT         NOT NULL AUTO_INCREMENT,
    bill_id           BIGINT         NOT NULL,
    action            VARCHAR(20)    NOT NULL,
    action_by         VARCHAR(100)   NOT NULL,
    source_department VARCHAR(20)    NOT NULL,
    amount            DECIMAL(15, 2) NOT NULL,
    remarks           VARCHAR(300)   NULL,
    action_at         DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_approval_audit_logs PRIMARY KEY (id),
    CONSTRAINT chk_audit_action CHECK (action IN ('SUBMITTED', 'SYNCED', 'APPROVED', 'REJECTED', 'PAID')),
    CONSTRAINT chk_audit_dept CHECK (source_department IN ('EMPLOYEE', 'HR', 'ADMIN')),
    CONSTRAINT fk_audit_bill
        FOREIGN KEY (bill_id) REFERENCES finance_bills (id)
        ON DELETE CASCADE,

    INDEX idx_audit_bill (bill_id),
    INDEX idx_audit_department (source_department),
    INDEX idx_audit_action (action)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 5. Sample Seed Records (EMPLOYEE, HR, and ADMIN modules)
-- ============================================================================

-- 5a. FY 2026 Department Budgets
INSERT INTO department_budgets (department, budget_year, allocated_amount, spent_amount, notes, updated_at) VALUES
    ('EMPLOYEE', 2026, 800000.00, 18500.00, 'FY 2026 Employee Travel & Reimbursement Budget', NOW(6)),
    ('HR',       2026, 1200000.00, 65000.00, 'FY 2026 HR Recruitment, Training & Welfare Budget', NOW(6)),
    ('ADMIN',    2026, 2500000.00, 180000.00, 'FY 2026 Admin Operational Expenditure Budget', NOW(6));

-- 5b. ADMIN Bills
INSERT INTO finance_bills (
    bill_code, source_department, source_reference_code, source_expense_id,
    title, description, category, submitted_by, amount, bill_date,
    invoice_number, invoice_date, invoice_amount,
    status, finance_head_name, approved_at, approval_remarks,
    payment_mode, payment_reference, payment_date, paid_by, created_at, updated_at
) VALUES (
    'FIN-2026-ADM001', 'ADMIN', 'ADM-2026-RENT01', 1,
    'December 2026 Office Rent', 'Monthly building lease for Pune office floor 4',
    'OFFICE_RENT', 'Priya Sharma', 180000.00, '2026-12-05',
    'INV-RENT-2026-12', '2026-12-05', 180000.00,
    'PAID', 'Sandeep Kulkarni', NOW(6), 'Approved as per lease agreement',
    'BANK', 'NEFT-FIN-20261206-01', '2026-12-06', 'Sandeep Kulkarni', NOW(6), NOW(6)
);

INSERT INTO finance_bills (
    bill_code, source_department, source_reference_code, source_expense_id,
    title, description, category, submitted_by, amount, bill_date,
    invoice_number, invoice_date, invoice_amount,
    status, created_at, updated_at
) VALUES (
    'FIN-2026-ADM002', 'ADMIN', 'ADM-2026-UTIL01', 3,
    'Office Electricity & Internet Bill', 'Monthly electricity and leased-line broadband charges',
    'UTILITIES', 'Priya Sharma', 35000.00, '2026-12-15',
    'INV-UTIL-2026-12', '2026-12-15', 35000.00,
    'PENDING_APPROVAL', NOW(6), NOW(6)
);

-- 5c. HR Bills
INSERT INTO finance_bills (
    bill_code, source_department, source_reference_code,
    title, description, category, submitted_by, amount, bill_date,
    invoice_number, invoice_date, invoice_amount,
    status, finance_head_name, approved_at, approval_remarks,
    payment_mode, payment_reference, payment_date, paid_by, created_at, updated_at
) VALUES (
    'FIN-2026-HR0001', 'HR', 'HR-2026-TRN01',
    'Java 21 & Spring Boot Bootcamp', 'Technical training program for fresher engineering batch',
    'TRAINING_DEVELOPMENT', 'Anjali Mehta', 65000.00, '2026-12-08',
    'INV-HR-TRN-2026-01', '2026-12-08', 65000.00,
    'PAID', 'Sandeep Kulkarni', NOW(6), 'Approved under Q4 L&D plan',
    'BANK', 'NEFT-FIN-20261209-02', '2026-12-09', 'Sandeep Kulkarni', NOW(6), NOW(6)
);

INSERT INTO finance_bills (
    bill_code, source_department, source_reference_code,
    title, description, category, submitted_by, amount, bill_date,
    invoice_number, invoice_date, invoice_amount,
    status, created_at, updated_at
) VALUES (
    'FIN-2026-HR0002', 'HR', 'HR-2026-REC01',
    'Job Portal Annual Subscription', 'Hiring package for engineering and QA recruitment',
    'RECRUITMENT', 'Anjali Mehta', 42000.00, '2026-12-19',
    'INV-HR-REC-2026-09', '2026-12-19', 42000.00,
    'PENDING_APPROVAL', NOW(6), NOW(6)
);

-- 5d. EMPLOYEE Bills
INSERT INTO finance_bills (
    bill_code, source_department, source_reference_code,
    title, description, category, submitted_by, amount, bill_date,
    invoice_number, invoice_date, invoice_amount,
    status, finance_head_name, approved_at, approval_remarks,
    payment_mode, payment_reference, payment_date, paid_by, created_at, updated_at
) VALUES (
    'FIN-2026-EMP001', 'EMPLOYEE', 'EMP-2026-TRV01',
    'Pune to Mumbai Client Visit', 'Train tickets, local cab, and meals for client meeting',
    'TRAVEL', 'Rohit Deshmukh', 18500.00, '2026-12-10',
    'REC-EMP-2026-101', '2026-12-10', 18500.00,
    'PAID', 'Sandeep Kulkarni', NOW(6), 'Bills verified with travel policy',
    'UPI', 'UPI-FIN-20261211-03', '2026-12-11', 'Sandeep Kulkarni', NOW(6), NOW(6)
);

INSERT INTO finance_bills (
    bill_code, source_department, source_reference_code,
    title, description, category, submitted_by, amount, bill_date,
    invoice_number, invoice_date, invoice_amount,
    status, created_at, updated_at
) VALUES (
    'FIN-2026-EMP002', 'EMPLOYEE', 'EMP-2026-EXP01',
    'Client Lunch Reimbursement', 'Official business meeting lunch with enterprise client',
    'EMPLOYEE_EXPENSES', 'Sneha Patil', 4800.00, '2026-12-20',
    'REC-EMP-2026-112', '2026-12-20', 4800.00,
    'PENDING_APPROVAL', NOW(6), NOW(6)
);

-- 5e. Audit Logs for sample bills
INSERT INTO approval_audit_logs (bill_id, action, action_by, source_department, amount, remarks, action_at) VALUES
    ((SELECT id FROM finance_bills WHERE bill_code = 'FIN-2026-ADM001'), 'SYNCED',    'Priya Sharma',     'ADMIN',    180000.00, 'Synced from admin-expense-service (ADM-2026-RENT01)', NOW(6)),
    ((SELECT id FROM finance_bills WHERE bill_code = 'FIN-2026-ADM001'), 'APPROVED',  'Sandeep Kulkarni', 'ADMIN',    180000.00, 'Approved as per lease agreement', NOW(6)),
    ((SELECT id FROM finance_bills WHERE bill_code = 'FIN-2026-ADM001'), 'PAID',      'Sandeep Kulkarni', 'ADMIN',    180000.00, 'Paid via BANK (Ref: NEFT-FIN-20261206-01)', NOW(6)),
    ((SELECT id FROM finance_bills WHERE bill_code = 'FIN-2026-ADM002'), 'SYNCED',    'Priya Sharma',     'ADMIN',     35000.00, 'Synced from admin-expense-service (ADM-2026-UTIL01)', NOW(6)),
    ((SELECT id FROM finance_bills WHERE bill_code = 'FIN-2026-HR0001'), 'SUBMITTED', 'Anjali Mehta',     'HR',        65000.00, 'Submitted for Finance Head approval', NOW(6)),
    ((SELECT id FROM finance_bills WHERE bill_code = 'FIN-2026-HR0001'), 'APPROVED',  'Sandeep Kulkarni', 'HR',        65000.00, 'Approved under Q4 L&D plan', NOW(6)),
    ((SELECT id FROM finance_bills WHERE bill_code = 'FIN-2026-HR0001'), 'PAID',      'Sandeep Kulkarni', 'HR',        65000.00, 'Paid via BANK (Ref: NEFT-FIN-20261209-02)', NOW(6)),
    ((SELECT id FROM finance_bills WHERE bill_code = 'FIN-2026-HR0002'), 'SUBMITTED', 'Anjali Mehta',     'HR',        42000.00, 'Submitted for Finance Head approval', NOW(6)),
    ((SELECT id FROM finance_bills WHERE bill_code = 'FIN-2026-EMP001'), 'SUBMITTED', 'Rohit Deshmukh',   'EMPLOYEE',  18500.00, 'Submitted for Finance Head approval', NOW(6)),
    ((SELECT id FROM finance_bills WHERE bill_code = 'FIN-2026-EMP001'), 'APPROVED',  'Sandeep Kulkarni', 'EMPLOYEE',  18500.00, 'Bills verified with travel policy', NOW(6)),
    ((SELECT id FROM finance_bills WHERE bill_code = 'FIN-2026-EMP001'), 'PAID',      'Sandeep Kulkarni', 'EMPLOYEE',  18500.00, 'Paid via UPI (Ref: UPI-FIN-20261211-03)', NOW(6)),
    ((SELECT id FROM finance_bills WHERE bill_code = 'FIN-2026-EMP002'), 'SUBMITTED', 'Sneha Patil',      'EMPLOYEE',   4800.00, 'Submitted for Finance Head approval', NOW(6));


