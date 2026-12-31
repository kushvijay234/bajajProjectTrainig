-- ============================================================================
-- Module 3 - Authentication & Role Management Service (auth-service)
-- Complete MySQL 8.x Script: Database -> roles table -> employees table -> Seed
-- ============================================================================
-- Default demo password for all 4 accounts below: pass123
-- (BCrypt hash generated with Spring Security BCryptPasswordEncoder)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS auth_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE auth_db;

-- Uncomment to reset:
-- DROP TABLE IF EXISTS employees;
-- DROP TABLE IF EXISTS roles;

-- ============================================================================
-- 1. Table: roles
-- ============================================================================
CREATE TABLE IF NOT EXISTS roles (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    role_name   VARCHAR(30)  NOT NULL,
    description VARCHAR(200) NULL,

    CONSTRAINT pk_roles PRIMARY KEY (id),
    CONSTRAINT uk_roles_name UNIQUE (role_name),
    CONSTRAINT chk_role_name CHECK (
        role_name IN ('EMPLOYEE', 'HR', 'ADMIN', 'FINANCE_HEAD')
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 2. Table: employees (Many-to-One with roles via role_id)
-- ============================================================================
CREATE TABLE IF NOT EXISTS employees (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    employee_code VARCHAR(30)  NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(120) NOT NULL,
    password      VARCHAR(255) NOT NULL,
    department    VARCHAR(30)  NOT NULL,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    role_id       BIGINT       NOT NULL,
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_employees PRIMARY KEY (id),
    CONSTRAINT uk_employees_code UNIQUE (employee_code),
    CONSTRAINT uk_employees_email UNIQUE (email),
    CONSTRAINT fk_employees_role
        FOREIGN KEY (role_id) REFERENCES roles (id),

    INDEX idx_employees_email (email),
    INDEX idx_employees_role (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 3. Seed Roles
-- ============================================================================
INSERT INTO roles (role_name, description) VALUES
    ('EMPLOYEE',     'Submit and track individual expense claims and reimbursements'),
    ('HR',           'Manage HR recruitment, training, welfare, onboarding, and payroll expenses'),
    ('ADMIN',        'Manage office rent, utilities, stationery, maintenance, IT, housekeeping, and security expenses'),
    ('FINANCE_HEAD', 'Central bill approval, department budgets, cross-service sync, and consolidated financial reporting');

-- ============================================================================
-- 4. Seed Employees (Password for all 4 accounts: pass123)
-- ============================================================================
INSERT INTO employees (employee_code, full_name, email, password, department, active, role_id, created_at) VALUES
    (
        'EMP-101', 'Rohit Deshmukh', 'employee@office.com',
        '$2a$10$yXhw/AGTvXxQtSckwR32H.mmKz66gr0KS8Ya.OWYO0f2AMr7opuuy',
        'EMPLOYEE', TRUE,
        (SELECT id FROM roles WHERE role_name = 'EMPLOYEE'),
        NOW(6)
    ),
    (
        'HR-101', 'Anjali Mehta', 'hr@office.com',
        '$2a$10$yXhw/AGTvXxQtSckwR32H.mmKz66gr0KS8Ya.OWYO0f2AMr7opuuy',
        'HR', TRUE,
        (SELECT id FROM roles WHERE role_name = 'HR'),
        NOW(6)
    ),
    (
        'ADM-101', 'Priya Sharma', 'admin@office.com',
        '$2a$10$yXhw/AGTvXxQtSckwR32H.mmKz66gr0KS8Ya.OWYO0f2AMr7opuuy',
        'ADMIN', TRUE,
        (SELECT id FROM roles WHERE role_name = 'ADMIN'),
        NOW(6)
    ),
    (
        'FIN-101', 'Sandeep Kulkarni', 'finance@office.com',
        '$2a$10$yXhw/AGTvXxQtSckwR32H.mmKz66gr0KS8Ya.OWYO0f2AMr7opuuy',
        'FINANCE_HEAD', TRUE,
        (SELECT id FROM roles WHERE role_name = 'FINANCE_HEAD'),
        NOW(6)
    );

-- ============================================================================
-- 5. Quick Verification Queries
-- ============================================================================
-- SELECT e.employee_code, e.full_name, e.email, e.department, r.role_name
-- FROM employees e
-- JOIN roles r ON e.role_id = r.id;
