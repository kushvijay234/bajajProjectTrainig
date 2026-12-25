-- ============================================================================
-- Module 3 - Office Expenditure Management System (Admin Expense Service)
-- Complete MySQL 8.x Database Script: Database -> Tables -> Indexes -> Seed Data
-- ============================================================================
-- How to run:
--   Option 1 (MySQL Workbench): Open this file and click Execute (lightning icon)
--   Option 2 (CLI): mysql -u root -p < sql/admin_expense_mysql.sql
-- ============================================================================

-- 1. Create Database
CREATE DATABASE IF NOT EXISTS admin_expense_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE admin_expense_db;

-- Drop existing tables in child-to-parent order (uncomment for a fresh reset)
-- DROP TABLE IF EXISTS ledger_entries;
-- DROP TABLE IF EXISTS payment_records;
-- DROP TABLE IF EXISTS admin_expenses;
-- DROP TABLE IF EXISTS department_budgets;

-- ============================================================================
-- 2. Table: department_budgets
--    Entity: com.bajaj.office.admin.entity.DepartmentBudget
-- ============================================================================
CREATE TABLE IF NOT EXISTS department_budgets (
    id                BIGINT         NOT NULL AUTO_INCREMENT,
    department_name   VARCHAR(30)    NOT NULL DEFAULT 'ADMIN',
    budget_year       INT            NOT NULL,
    allocated_amount  DECIMAL(15, 2) NOT NULL,
    reserved_amount   DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    spent_amount      DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    notes             VARCHAR(250)   NULL,
    updated_at        DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_department_budgets PRIMARY KEY (id),
    CONSTRAINT uk_department_budgets_dept_year UNIQUE (department_name, budget_year),
    CONSTRAINT chk_budget_year CHECK (budget_year BETWEEN 2020 AND 2100),
    CONSTRAINT chk_budget_amounts CHECK (
        allocated_amount > 0 AND reserved_amount >= 0 AND spent_amount >= 0
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 3. Table: admin_expenses
--    Entity: com.bajaj.office.admin.entity.AdminExpense
-- ============================================================================
CREATE TABLE IF NOT EXISTS admin_expenses (
    id                           BIGINT         NOT NULL AUTO_INCREMENT,
    expense_code                 VARCHAR(30)    NOT NULL,
    title                        VARCHAR(150)   NOT NULL,
    purpose                      VARCHAR(500)   NOT NULL,
    category                     VARCHAR(30)    NOT NULL,
    department_name              VARCHAR(30)    NOT NULL DEFAULT 'ADMIN',
    amount                       DECIMAL(15, 2) NOT NULL,
    expense_date                 DATE           NOT NULL,
    status                       VARCHAR(30)    NOT NULL DEFAULT 'INITIATED',
    budget_verified              BOOLEAN        NOT NULL DEFAULT FALSE,
    requested_by                 VARCHAR(100)   NOT NULL,
    dept_head_approved_by        VARCHAR(100)   NULL,
    dept_head_approved_at        DATETIME(6)    NULL,
    finance_approved_by          VARCHAR(100)   NULL,
    finance_approved_at          DATETIME(6)    NULL,
    approval_remarks             VARCHAR(250)   NULL,
    rejection_reason             VARCHAR(250)   NULL,
    execution_notes              VARCHAR(500)   NULL,
    executed_at                  DATETIME(6)    NULL,
    finance_verified_by          VARCHAR(100)   NULL,
    finance_verified_at          DATETIME(6)    NULL,
    finance_verification_remarks VARCHAR(300)   NULL,
    created_at                   DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at                   DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_admin_expenses PRIMARY KEY (id),
    CONSTRAINT uk_admin_expenses_code UNIQUE (expense_code),
    CONSTRAINT chk_expense_amount CHECK (amount > 0),
    CONSTRAINT chk_expense_category CHECK (
        category IN (
            'OFFICE_RENT', 'UTILITIES', 'STATIONERY', 'MAINTENANCE',
            'IT_EXPENSES', 'HOUSEKEEPING', 'SECURITY', 'ADMINISTRATIVE', 'MISCELLANEOUS'
        )
    ),
    CONSTRAINT chk_expense_status CHECK (
        status IN (
            'INITIATED', 'BUDGET_VERIFIED', 'BUDGET_EXCEEDED', 'DEPT_HEAD_APPROVED',
            'FINANCE_APPROVED', 'REJECTED', 'EXECUTED', 'FINANCE_VERIFIED', 'PAID'
        )
    ),

    INDEX idx_admin_expenses_status (status),
    INDEX idx_admin_expenses_category (category),
    INDEX idx_admin_expenses_date (expense_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 4. Table: payment_records (One-to-One with admin_expenses)
--    Entity: com.bajaj.office.admin.entity.PaymentRecord
-- ============================================================================
CREATE TABLE IF NOT EXISTS payment_records (
    id                BIGINT         NOT NULL AUTO_INCREMENT,
    expense_id        BIGINT         NOT NULL,
    payment_reference VARCHAR(60)    NOT NULL,
    payment_mode      VARCHAR(20)    NOT NULL,
    paid_amount       DECIMAL(15, 2) NOT NULL,
    payment_date      DATE           NOT NULL,
    paid_by           VARCHAR(100)   NOT NULL,
    remarks           VARCHAR(300)   NULL,
    created_at        DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_payment_records PRIMARY KEY (id),
    CONSTRAINT uk_payment_records_expense UNIQUE (expense_id),
    CONSTRAINT uk_payment_records_reference UNIQUE (payment_reference),
    CONSTRAINT chk_payment_amount CHECK (paid_amount > 0),
    CONSTRAINT chk_payment_mode CHECK (
        payment_mode IN ('BANK', 'CASH', 'UPI', 'CHEQUE')
    ),
    CONSTRAINT fk_payment_records_expense
        FOREIGN KEY (expense_id) REFERENCES admin_expenses (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 5. Table: ledger_entries (Many-to-One with admin_expenses)
--    Entity: com.bajaj.office.admin.entity.LedgerEntry
-- ============================================================================
CREATE TABLE IF NOT EXISTS ledger_entries (
    id               BIGINT         NOT NULL AUTO_INCREMENT,
    expense_id       BIGINT         NOT NULL,
    entry_date       DATE           NOT NULL,
    entry_type       VARCHAR(20)    NOT NULL,
    department_name  VARCHAR(30)    NOT NULL DEFAULT 'ADMIN',
    category         VARCHAR(30)    NOT NULL,
    debit_amount     DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    credit_amount    DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    description      VARCHAR(300)   NOT NULL,
    reference_number VARCHAR(60)    NULL,
    created_at       DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_ledger_entries PRIMARY KEY (id),
    CONSTRAINT chk_ledger_entry_type CHECK (
        entry_type IN ('EXPENDITURE', 'PAYABLE', 'PAYMENT')
    ),
    CONSTRAINT chk_ledger_category CHECK (
        category IN (
            'OFFICE_RENT', 'UTILITIES', 'STATIONERY', 'MAINTENANCE',
            'IT_EXPENSES', 'HOUSEKEEPING', 'SECURITY', 'ADMINISTRATIVE', 'MISCELLANEOUS'
        )
    ),
    CONSTRAINT chk_ledger_amounts CHECK (debit_amount >= 0 AND credit_amount >= 0),
    CONSTRAINT fk_ledger_entries_expense
        FOREIGN KEY (expense_id) REFERENCES admin_expenses (id)
        ON DELETE CASCADE,

    INDEX idx_ledger_entries_expense (expense_id),
    INDEX idx_ledger_entries_type (entry_type),
    INDEX idx_ledger_entries_date (entry_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 6. Sample Seed Data / Records
-- ============================================================================

INSERT INTO department_budgets (
    department_name, budget_year, allocated_amount, reserved_amount, spent_amount, notes, updated_at
) VALUES (
    'ADMIN', 2026, 2500000.00, 35000.00, 180000.00,
    'FY 2026 Admin Department Operational Budget', NOW(6)
);

INSERT INTO admin_expenses (
    expense_code, title, purpose, category, department_name, amount, expense_date,
    status, budget_verified, requested_by,
    dept_head_approved_by, dept_head_approved_at,
    finance_approved_by, finance_approved_at,
    approval_remarks, rejection_reason, execution_notes, executed_at,
    finance_verified_by, finance_verified_at, finance_verification_remarks,
    created_at, updated_at
) VALUES (
    'ADM-2026-RENT01',
    'December 2026 Office Rent',
    'Monthly building lease for Pune office floor 4',
    'OFFICE_RENT',
    'ADMIN',
    180000.00,
    '2026-12-05',
    'PAID',
    TRUE,
    'Priya Sharma',
    'Rajesh Nair', NOW(6),
    'Meera Iyer', NOW(6),
    'Finance approved above 50k limit',
    NULL,
    'Rent period covered: 01 Dec 2026 to 31 Dec 2026', NOW(6),
    'Meera Iyer', NOW(6), 'Amount and approvals verified',
    NOW(6), NOW(6)
);

INSERT INTO admin_expenses (
    expense_code, title, purpose, category, department_name, amount, expense_date,
    status, budget_verified, requested_by, created_at, updated_at
) VALUES (
    'ADM-2026-STAT01',
    'Q4 Stationery Refill',
    'A4 paper bundles, box files, markers, and pens',
    'STATIONERY',
    'ADMIN',
    12500.00,
    '2026-12-18',
    'INITIATED',
    FALSE,
    'Karan Patil',
    NOW(6), NOW(6)
);

INSERT INTO admin_expenses (
    expense_code, title, purpose, category, department_name, amount, expense_date,
    status, budget_verified, requested_by, created_at, updated_at
) VALUES (
    'ADM-2026-UTIL01',
    'Office Electricity & Internet Bill',
    'Monthly electricity and leased-line broadband charges',
    'UTILITIES',
    'ADMIN',
    35000.00,
    '2026-12-15',
    'BUDGET_VERIFIED',
    TRUE,
    'Priya Sharma',
    NOW(6), NOW(6)
);

INSERT INTO payment_records (
    expense_id, payment_reference, payment_mode, paid_amount, payment_date, paid_by, remarks, created_at
) VALUES (
    (SELECT id FROM admin_expenses WHERE expense_code = 'ADM-2026-RENT01'),
    'NEFT-20261206-001',
    'BANK',
    180000.00,
    '2026-12-06',
    'Meera Iyer',
    'Paid via HDFC corporate bank account',
    NOW(6)
);

INSERT INTO ledger_entries (
    expense_id, entry_date, entry_type, department_name, category,
    debit_amount, credit_amount, description, reference_number, created_at
) VALUES
    (
        (SELECT id FROM admin_expenses WHERE expense_code = 'ADM-2026-RENT01'),
        '2026-12-05', 'EXPENDITURE', 'ADMIN', 'OFFICE_RENT',
        180000.00, 0.00,
        'Expenditure booked for December 2026 Office Rent',
        'ADM-2026-RENT01', NOW(6)
    ),
    (
        (SELECT id FROM admin_expenses WHERE expense_code = 'ADM-2026-RENT01'),
        '2026-12-05', 'PAYABLE', 'ADMIN', 'OFFICE_RENT',
        0.00, 180000.00,
        'Payable created for December 2026 Office Rent',
        'ADM-2026-RENT01', NOW(6)
    ),
    (
        (SELECT id FROM admin_expenses WHERE expense_code = 'ADM-2026-RENT01'),
        '2026-12-06', 'PAYMENT', 'ADMIN', 'OFFICE_RENT',
        180000.00, 0.00,
        'Payment settled via BANK for December 2026 Office Rent',
        'NEFT-20261206-001', NOW(6)
    );

-- ============================================================================
-- 7. Quick Verification Queries (optional)
-- ============================================================================
-- SHOW TABLES;
-- SELECT * FROM department_budgets;
-- SELECT * FROM admin_expenses;
-- SELECT * FROM payment_records;
-- SELECT * FROM ledger_entries;
