-- ============================================================================
-- Module 3 - Office Expenditure Management System (Employee Expense Service)
-- Complete MySQL 8.x Script: Database -> Tables -> Indexes -> Seed Records
-- Categories: OFFICIAL_TRAVEL, LOCAL_CONVEYANCE, FOOD_ACCOMMODATION,
--             BUSINESS_MEETING, EMPLOYEE_REIMBURSEMENT, MOBILE_INTERNET
-- ============================================================================
-- How to run:
--   MySQL Workbench: Open this file and click Execute
--   CLI: mysql -u root -p < sql/employee_expense_mysql.sql
-- ============================================================================

-- 1. Create Database
CREATE DATABASE IF NOT EXISTS employee_expense_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE employee_expense_db;

-- Uncomment to reset tables:
-- DROP TABLE IF EXISTS claim_payments;
-- DROP TABLE IF EXISTS employee_expense_claims;

-- ============================================================================
-- 2. Table: employee_expense_claims
--    Entity: com.bajaj.office.employee.entity.EmployeeExpenseClaim
-- ============================================================================
CREATE TABLE IF NOT EXISTS employee_expense_claims (
    id                  BIGINT         NOT NULL AUTO_INCREMENT,
    claim_code          VARCHAR(30)    NOT NULL,
    employee_id         VARCHAR(40)    NOT NULL,
    employee_name       VARCHAR(100)   NOT NULL,
    department_name     VARCHAR(30)    NOT NULL DEFAULT 'EMPLOYEE',
    category            VARCHAR(35)    NOT NULL,
    title               VARCHAR(150)   NOT NULL,
    business_purpose    VARCHAR(500)   NOT NULL,
    amount              DECIMAL(15, 2) NOT NULL,
    expense_date        DATE           NOT NULL,
    status              VARCHAR(30)    NOT NULL DEFAULT 'SUBMITTED',
    manager_verified_by VARCHAR(100)   NULL,
    manager_verified_at DATETIME(6)    NULL,
    manager_remarks     VARCHAR(250)   NULL,
    hr_approved_by      VARCHAR(100)   NULL,
    hr_approved_at      DATETIME(6)    NULL,
    hr_remarks          VARCHAR(250)   NULL,
    admin_approved_by   VARCHAR(100)   NULL,
    admin_approved_at   DATETIME(6)    NULL,
    admin_remarks       VARCHAR(250)   NULL,
    finance_verified_by VARCHAR(100)   NULL,
    finance_verified_at DATETIME(6)    NULL,
    finance_remarks     VARCHAR(250)   NULL,
    approved_by         VARCHAR(100)   NULL,
    approved_at         DATETIME(6)    NULL,
    approval_remarks    VARCHAR(250)   NULL,
    rejection_reason    VARCHAR(250)   NULL,
    created_at          DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_employee_expense_claims PRIMARY KEY (id),
    CONSTRAINT uk_employee_claims_code UNIQUE (claim_code),
    CONSTRAINT chk_claim_amount CHECK (amount > 0),
    CONSTRAINT chk_claim_category CHECK (
        category IN (
            'OFFICIAL_TRAVEL',
            'LOCAL_CONVEYANCE',
            'FOOD_ACCOMMODATION',
            'BUSINESS_MEETING',
            'EMPLOYEE_REIMBURSEMENT',
            'MOBILE_INTERNET'
        )
    ),
    CONSTRAINT chk_claim_status CHECK (
        status IN (
            'SUBMITTED',
            'HR_APPROVED',
            'ADMIN_APPROVED',
            'HR_ADMIN_APPROVED',
            'MANAGER_VERIFIED',
            'FINANCE_VERIFIED',
            'APPROVED',
            'REJECTED',
            'PAID'
        )
    ),

    INDEX idx_claims_employee_id (employee_id),
    INDEX idx_claims_status (status),
    INDEX idx_claims_category (category),
    INDEX idx_claims_date (expense_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 3. Table: claim_payments (One-to-One with employee_expense_claims)
--    Entity: com.bajaj.office.employee.entity.ClaimPayment
-- ============================================================================
CREATE TABLE IF NOT EXISTS claim_payments (
    id                BIGINT         NOT NULL AUTO_INCREMENT,
    claim_id          BIGINT         NOT NULL,
    payment_reference VARCHAR(60)    NOT NULL,
    payment_mode      VARCHAR(20)    NOT NULL,
    paid_amount       DECIMAL(15, 2) NOT NULL,
    payment_date      DATE           NOT NULL,
    paid_by           VARCHAR(100)   NOT NULL,
    remarks           VARCHAR(300)   NULL,
    created_at        DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_claim_payments PRIMARY KEY (id),
    CONSTRAINT uk_claim_payments_claim UNIQUE (claim_id),
    CONSTRAINT uk_claim_payments_ref UNIQUE (payment_reference),
    CONSTRAINT chk_claim_payment_amount CHECK (paid_amount > 0),
    CONSTRAINT chk_claim_payment_mode CHECK (
        payment_mode IN ('BANK', 'CASH', 'UPI', 'CHEQUE')
    ),
    CONSTRAINT fk_claim_payments_claim
        FOREIGN KEY (claim_id) REFERENCES employee_expense_claims (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 4. Sample Seed Records (Covering all 6 Employee categories)
-- ============================================================================

INSERT INTO employee_expense_claims (
    claim_code, employee_id, employee_name, department_name, category,
    title, business_purpose, amount, expense_date, status,
    manager_verified_by, manager_verified_at, manager_remarks,
    finance_verified_by, finance_verified_at, finance_remarks,
    approved_by, approved_at, approval_remarks,
    created_at, updated_at
) VALUES
    (
        'EMP-2026-TRV001', 'EMP-101', 'Rohit Deshmukh', 'EMPLOYEE', 'OFFICIAL_TRAVEL',
        'Pune to Mumbai Client Visit', 'Train and cab fare for quarterly client review meeting',
        12500.00, '2026-12-10', 'PAID',
        'Vikram Joshi', NOW(6), 'Business trip verified',
        'Meera Iyer', NOW(6), 'Within travel policy limit',
        'Sandeep Kulkarni', NOW(6), 'Approved for reimbursement',
        NOW(6), NOW(6)
    ),
    (
        'EMP-2026-LOC001', 'EMP-102', 'Sneha Patil', 'EMPLOYEE', 'LOCAL_CONVEYANCE',
        'Local Client Site Cab', 'Round-trip cab fare from Hinjewadi office to Baner client office',
        850.00, '2026-12-14', 'APPROVED',
        'Vikram Joshi', NOW(6), 'Client visit confirmed',
        'Meera Iyer', NOW(6), 'Within local conveyance cap',
        'Sandeep Kulkarni', NOW(6), 'Approved',
        NOW(6), NOW(6)
    ),
    (
        'EMP-2026-FOD001', 'EMP-101', 'Rohit Deshmukh', 'EMPLOYEE', 'FOOD_ACCOMMODATION',
        'Mumbai Hotel Stay & Meals', 'One night hotel stay and meals during client onboarding',
        6200.00, '2026-12-11', 'FINANCE_VERIFIED',
        'Vikram Joshi', NOW(6), 'Verified stay dates',
        'Meera Iyer', NOW(6), 'Within daily allowance policy',
        NULL, NULL, NULL,
        NOW(6), NOW(6)
    ),
    (
        'EMP-2026-MTG001', 'EMP-103', 'Amit Kulkarni', 'EMPLOYEE', 'BUSINESS_MEETING',
        'Enterprise Client Lunch', 'Official business meeting lunch with 4 client stakeholders',
        4800.00, '2026-12-18', 'MANAGER_VERIFIED',
        'Vikram Joshi', NOW(6), 'Approved client meeting expense',
        NULL, NULL, NULL,
        NULL, NULL, NULL,
        NOW(6), NOW(6)
    ),
    (
        'EMP-2026-RMB001', 'EMP-104', 'Neha Sharma', 'EMPLOYEE', 'EMPLOYEE_REIMBURSEMENT',
        'Client Demo Printing & Supplies', 'Out-of-pocket spend for urgent presentation brochures',
        1650.00, '2026-12-20', 'SUBMITTED',
        NULL, NULL, NULL,
        NULL, NULL, NULL,
        NULL, NULL, NULL,
        NOW(6), NOW(6)
    ),
    (
        'EMP-2026-MOB001', 'EMP-102', 'Sneha Patil', 'EMPLOYEE', 'MOBILE_INTERNET',
        'December Mobile & Broadband', 'Monthly approved official mobile and home internet reimbursement',
        1200.00, '2026-12-21', 'SUBMITTED',
        NULL, NULL, NULL,
        NULL, NULL, NULL,
        NULL, NULL, NULL,
        NOW(6), NOW(6)
    );

INSERT INTO claim_payments (
    claim_id, payment_reference, payment_mode, paid_amount, payment_date, paid_by, remarks, created_at
) VALUES (
    (SELECT id FROM employee_expense_claims WHERE claim_code = 'EMP-2026-TRV001'),
    'UPI-EMP-20261212-01',
    'UPI',
    12500.00,
    '2026-12-12',
    'Meera Iyer',
    'Reimbursed to employee UPI account',
    NOW(6)
);

-- ============================================================================
-- 5. Quick Verification Queries (optional)
-- ============================================================================
-- SHOW TABLES;
-- SELECT * FROM employee_expense_claims;
-- SELECT * FROM claim_payments;
