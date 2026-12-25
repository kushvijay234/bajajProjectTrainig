-- ============================================================================
-- Module 3 - Office Expenditure Management System (HR Expense Service)
-- Complete MySQL 8.x Script: Database -> Tables -> Indexes -> Seed Records
-- Categories: RECRUITMENT, TRAINING_DEVELOPMENT, EMPLOYEE_WELFARE,
--             EMPLOYEE_ENGAGEMENT, EMPLOYEE_ONBOARDING,
--             PAYROLL_ADMINISTRATION, RECOGNITION_REWARDS
-- ============================================================================
-- How to run:
--   MySQL Workbench: Open this file and click Execute
--   CLI: mysql -u root -p < sql/hr_expense_mysql.sql
-- ============================================================================

-- 1. Create Database
CREATE DATABASE IF NOT EXISTS hr_expense_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE hr_expense_db;

-- Uncomment to reset tables:
-- DROP TABLE IF EXISTS hr_payments;
-- DROP TABLE IF EXISTS hr_expenses;

-- ============================================================================
-- 2. Table: hr_expenses
--    Entity: com.bajaj.office.hr.entity.HrExpense
-- ============================================================================
CREATE TABLE IF NOT EXISTS hr_expenses (
    id                    BIGINT         NOT NULL AUTO_INCREMENT,
    expense_code          VARCHAR(30)    NOT NULL,
    title                 VARCHAR(150)   NOT NULL,
    purpose               VARCHAR(500)   NOT NULL,
    category              VARCHAR(35)    NOT NULL,
    department_name       VARCHAR(30)    NOT NULL DEFAULT 'HR',
    event_or_program_name VARCHAR(150)   NULL,
    employee_count        INT            NULL,
    amount                DECIMAL(15, 2) NOT NULL,
    expense_date          DATE           NOT NULL,
    requested_by          VARCHAR(100)   NOT NULL,
    status                VARCHAR(30)    NOT NULL DEFAULT 'INITIATED',
    hr_head_approved_by   VARCHAR(100)   NULL,
    hr_head_approved_at   DATETIME(6)    NULL,
    approval_remarks      VARCHAR(250)   NULL,
    finance_verified_by   VARCHAR(100)   NULL,
    finance_verified_at   DATETIME(6)    NULL,
    finance_remarks       VARCHAR(250)   NULL,
    rejection_reason      VARCHAR(250)   NULL,
    created_at            DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at            DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_hr_expenses PRIMARY KEY (id),
    CONSTRAINT uk_hr_expenses_code UNIQUE (expense_code),
    CONSTRAINT chk_hr_expense_amount CHECK (amount > 0),
    CONSTRAINT chk_hr_employee_count CHECK (employee_count IS NULL OR employee_count >= 0),
    CONSTRAINT chk_hr_category CHECK (
        category IN (
            'RECRUITMENT',
            'TRAINING_DEVELOPMENT',
            'EMPLOYEE_WELFARE',
            'EMPLOYEE_ENGAGEMENT',
            'EMPLOYEE_ONBOARDING',
            'PAYROLL_ADMINISTRATION',
            'RECOGNITION_REWARDS'
        )
    ),
    CONSTRAINT chk_hr_status CHECK (
        status IN (
            'INITIATED',
            'HR_HEAD_APPROVED',
            'FINANCE_VERIFIED',
            'REJECTED',
            'PAID'
        )
    ),

    INDEX idx_hr_expenses_status (status),
    INDEX idx_hr_expenses_category (category),
    INDEX idx_hr_expenses_date (expense_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 3. Table: hr_payments (One-to-One with hr_expenses)
--    Entity: com.bajaj.office.hr.entity.HrPayment
-- ============================================================================
CREATE TABLE IF NOT EXISTS hr_payments (
    id                BIGINT         NOT NULL AUTO_INCREMENT,
    expense_id        BIGINT         NOT NULL,
    payment_reference VARCHAR(60)    NOT NULL,
    payment_mode      VARCHAR(20)    NOT NULL,
    paid_amount       DECIMAL(15, 2) NOT NULL,
    payment_date      DATE           NOT NULL,
    paid_by           VARCHAR(100)   NOT NULL,
    remarks           VARCHAR(300)   NULL,
    created_at        DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_hr_payments PRIMARY KEY (id),
    CONSTRAINT uk_hr_payments_expense UNIQUE (expense_id),
    CONSTRAINT uk_hr_payments_ref UNIQUE (payment_reference),
    CONSTRAINT chk_hr_payment_amount CHECK (paid_amount > 0),
    CONSTRAINT chk_hr_payment_mode CHECK (
        payment_mode IN ('BANK', 'CASH', 'UPI', 'CHEQUE')
    ),
    CONSTRAINT fk_hr_payments_expense
        FOREIGN KEY (expense_id) REFERENCES hr_expenses (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 4. Sample Seed Records (Covering all 7 HR categories)
-- ============================================================================

INSERT INTO hr_expenses (
    expense_code, title, purpose, category, department_name,
    event_or_program_name, employee_count, amount, expense_date, requested_by, status,
    hr_head_approved_by, hr_head_approved_at, approval_remarks,
    finance_verified_by, finance_verified_at, finance_remarks,
    created_at, updated_at
) VALUES
    (
        'HR-2026-TRN001', 'Java 21 & Spring Boot Bootcamp',
        'Technical training program and certifications for fresher batch',
        'TRAINING_DEVELOPMENT', 'HR', 'Fresher Engineering Bootcamp Q4', 25,
        65000.00, '2026-12-08', 'Anjali Mehta', 'PAID',
        'Kavita Rao', NOW(6), 'Approved under Q4 L&D plan',
        'Meera Iyer', NOW(6), 'Budget and proposal verified',
        NOW(6), NOW(6)
    ),
    (
        'HR-2026-REC001', 'Job Portal Annual Subscription',
        'Annual recruitment portal package and hiring ads for tech roles',
        'RECRUITMENT', 'HR', 'FY 2026 Campus & Lateral Hiring', NULL,
        42000.00, '2026-12-10', 'Anjali Mehta', 'FINANCE_VERIFIED',
        'Kavita Rao', NOW(6), 'Approved for hiring pipeline',
        'Meera Iyer', NOW(6), 'Verified against recruitment plan',
        NOW(6), NOW(6)
    ),
    (
        'HR-2026-WLF001', 'Annual Employee Health Camp',
        'On-site general health checkup and wellness consultation',
        'EMPLOYEE_WELFARE', 'HR', 'Wellness Week 2026', 120,
        55000.00, '2026-12-12', 'Riya Deshpande', 'HR_HEAD_APPROVED',
        'Kavita Rao', NOW(6), 'Approved welfare initiative',
        NULL, NULL, NULL,
        NOW(6), NOW(6)
    ),
    (
        'HR-2026-ENG001', 'Year-End Celebration Event',
        'Venue decor, snacks, games, and team engagement activities',
        'EMPLOYEE_ENGAGEMENT', 'HR', 'Annual Day & New Year Gala', 150,
        75000.00, '2026-12-19', 'Riya Deshpande', 'INITIATED',
        NULL, NULL, NULL,
        NULL, NULL, NULL,
        NOW(6), NOW(6)
    ),
    (
        'HR-2026-ONB001', 'New Joiner Welcome Kits',
        'Laptop backpacks, notebooks, bottles, and ID badges for new hires',
        'EMPLOYEE_ONBOARDING', 'HR', 'December Onboarding Batch', 20,
        28000.00, '2026-12-03', 'Anjali Mehta', 'PAID',
        'Kavita Rao', NOW(6), 'Approved for December joiners',
        'Meera Iyer', NOW(6), 'Verified unit cost',
        NOW(6), NOW(6)
    ),
    (
        'HR-2026-PAY001', 'Payroll Processing Service Fee',
        'Monthly automated payroll and statutory compliance processing charge',
        'PAYROLL_ADMINISTRATION', 'HR', 'December 2026 Payroll Cycle', 150,
        18000.00, '2026-12-20', 'Siddharth Nair', 'HR_HEAD_APPROVED',
        'Kavita Rao', NOW(6), 'Monthly recurring payroll fee',
        NULL, NULL, NULL,
        NOW(6), NOW(6)
    ),
    (
        'HR-2026-RWD001', 'Q4 Star Performer Awards',
        'Trophies, certificates, and gift vouchers for top performers',
        'RECOGNITION_REWARDS', 'HR', 'Q4 Excellence Awards', 12,
        24000.00, '2026-12-21', 'Riya Deshpande', 'INITIATED',
        NULL, NULL, NULL,
        NULL, NULL, NULL,
        NOW(6), NOW(6)
    );

INSERT INTO hr_payments (
    expense_id, payment_reference, payment_mode, paid_amount, payment_date, paid_by, remarks, created_at
) VALUES
    (
        (SELECT id FROM hr_expenses WHERE expense_code = 'HR-2026-TRN001'),
        'NEFT-HR-20261209-01', 'BANK', 65000.00, '2026-12-09',
        'Meera Iyer', 'Settled via corporate HDFC bank account', NOW(6)
    ),
    (
        (SELECT id FROM hr_expenses WHERE expense_code = 'HR-2026-ONB001'),
        'UPI-HR-20261204-02', 'UPI', 28000.00, '2026-12-04',
        'Meera Iyer', 'Settled onboarding kit order', NOW(6)
    );

-- ============================================================================
-- 5. Quick Verification Queries (optional)
-- ============================================================================
-- SHOW TABLES;
-- SELECT * FROM hr_expenses;
-- SELECT * FROM hr_payments;
