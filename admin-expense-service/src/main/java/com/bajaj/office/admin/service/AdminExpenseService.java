package com.bajaj.office.admin.service;

import com.bajaj.office.admin.entity.AdminExpense;
import com.bajaj.office.admin.entity.DepartmentBudget;
import com.bajaj.office.admin.entity.PaymentRecord;
import com.bajaj.office.admin.repository.AdminExpenseRepository;
import com.bajaj.office.admin.repository.DepartmentBudgetRepository;
import com.bajaj.office.admin.repository.PaymentRecordRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class AdminExpenseService {

    private static final List<Map<String, String>> ADMIN_CATEGORIES = List.of(
            categoryInfo("OFFICE_RENT", "Office Rent", "ADMIN", "Building rent, office space"),
            categoryInfo("UTILITIES", "Utilities", "ADMIN", "Electricity, water, internet"),
            categoryInfo("STATIONERY", "Stationery", "ADMIN", "Paper, files, pens"),
            categoryInfo("MAINTENANCE", "Maintenance", "ADMIN", "AC, furniture, electrical"),
            categoryInfo("IT_EXPENSES", "IT Expenses", "ADMIN", "Software, hardware, cloud"),
            categoryInfo("HOUSEKEEPING", "Housekeeping", "ADMIN", "Cleaning, consumables"),
            categoryInfo("SECURITY", "Security", "ADMIN", "Security services"),
            categoryInfo("ADMINISTRATIVE", "Administrative", "ADMIN", "Courier, printing, documentation"),
            categoryInfo("MISCELLANEOUS", "Miscellaneous", "Based on request", "Other approved office expenses")
    );

    private static final Set<String> VALID_PAYMENT_MODES = Set.of("BANK", "CASH", "UPI", "CHEQUE");

    private final AdminExpenseRepository expenseRepository;
    private final PaymentRecordRepository paymentRepository;
    private final DepartmentBudgetRepository budgetRepository;
    private final BudgetService budgetService;
    private final LedgerService ledgerService;

    @Value("${app.approval.dept-head-limit:50000}")
    private BigDecimal deptHeadLimit;

    @Value("${app.department.name:ADMIN}")
    private String departmentName;

    public AdminExpenseService(AdminExpenseRepository expenseRepository,
                               PaymentRecordRepository paymentRepository,
                               DepartmentBudgetRepository budgetRepository,
                               BudgetService budgetService,
                               LedgerService ledgerService) {
        this.expenseRepository = expenseRepository;
        this.paymentRepository = paymentRepository;
        this.budgetRepository = budgetRepository;
        this.budgetService = budgetService;
        this.ledgerService = ledgerService;
    }

    /** Step 1 & Step 2: Expense Initiation and Classification. */
    @Transactional
    public AdminExpense createExpense(AdminExpense request) {
        if (request.getTitle() == null || request.getTitle().isBlank()
                || request.getPurpose() == null || request.getPurpose().isBlank()
                || request.getCategory() == null || request.getCategory().isBlank()
                || request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0
                || request.getExpenseDate() == null
                || request.getRequestedBy() == null || request.getRequestedBy().isBlank()) {
            throw new IllegalArgumentException("title, purpose, category, positive amount, expenseDate, and requestedBy are required");
        }

        request.setId(null);
        request.setExpenseCode(generateExpenseCode(request.getExpenseDate().getYear()));
        request.setCategory(request.getCategory().toUpperCase());
        request.setDepartmentName(departmentName);
        request.setStatus("INITIATED");
        request.setBudgetVerified(false);
        return expenseRepository.save(request);
    }

    public List<AdminExpense> getAllExpenses(String status,
                                             String category,
                                             Integer year,
                                             Integer month) {
        List<AdminExpense> expenses;
        if (year != null && month != null) {
            LocalDate start = LocalDate.of(year, month, 1);
            LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
            expenses = expenseRepository.findByExpenseDateBetween(start, end);
        } else if (year != null) {
            expenses = expenseRepository.findByExpenseDateBetween(
                    LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
        } else if (status != null && category != null) {
            expenses = expenseRepository.findByStatusAndCategory(status, category);
        } else if (status != null) {
            expenses = expenseRepository.findByStatus(status);
        } else if (category != null) {
            expenses = expenseRepository.findByCategory(category);
        } else {
            expenses = expenseRepository.findAll();
        }

        return expenses.stream()
                .filter(e -> status == null || status.equalsIgnoreCase(e.getStatus()))
                .filter(e -> category == null || category.equalsIgnoreCase(e.getCategory()))
                .toList();
    }

    public AdminExpense getExpenseById(Long id) {
        return expenseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Expense not found with ID: " + id));
    }

    public List<Map<String, String>> getAdminCategories() {
        return ADMIN_CATEGORIES;
    }

    /** Step 3: Budget Verification. */
    @Transactional
    public AdminExpense verifyBudget(Long id) {
        AdminExpense expense = getExpenseById(id);
        if (!"INITIATED".equals(expense.getStatus())
                && !"BUDGET_EXCEEDED".equals(expense.getStatus())) {
            throw new IllegalArgumentException("Budget can only be verified when status is INITIATED or BUDGET_EXCEEDED. Current: "
                    + expense.getStatus());
        }

        DepartmentBudget budget = budgetService.getBudgetByYear(expense.getExpenseDate().getYear());
        if (budget.getAvailableAmount().compareTo(expense.getAmount()) >= 0) {
            budget.setReservedAmount(budget.getReservedAmount().add(expense.getAmount()));
            budgetRepository.save(budget);

            expense.setBudgetVerified(true);
            expense.setStatus("BUDGET_VERIFIED");
        } else {
            expense.setBudgetVerified(false);
            expense.setStatus("BUDGET_EXCEEDED");
        }

        return expenseRepository.save(expense);
    }

    /** Step 4: Approval Workflow (DEPARTMENT_HEAD & FINANCE_MANAGER). */
    @Transactional
    public AdminExpense approveExpense(Long id, Map<String, Object> body) {
        AdminExpense expense = getExpenseById(id);

        String approverName = getRequiredString(body, "approverName");
        String role = getRequiredString(body, "role").toUpperCase();
        Boolean approved = body.get("approved") instanceof Boolean b ? b : Boolean.parseBoolean(String.valueOf(body.get("approved")));
        String remarks = body.get("remarks") != null ? String.valueOf(body.get("remarks")) : null;

        if (Boolean.FALSE.equals(approved)) {
            if (!"BUDGET_VERIFIED".equals(expense.getStatus())
                    && !"DEPT_HEAD_APPROVED".equals(expense.getStatus())) {
                throw new IllegalArgumentException("Expense cannot be rejected at status: " + expense.getStatus());
            }
            releaseReservedBudget(expense);
            expense.setStatus("REJECTED");
            expense.setRejectionReason(remarks != null ? remarks : "Rejected during approval");
            return expenseRepository.save(expense);
        }

        if ("DEPARTMENT_HEAD".equals(role)) {
            if (!"BUDGET_VERIFIED".equals(expense.getStatus())) {
                throw new IllegalArgumentException("Department Head can only approve when status is BUDGET_VERIFIED. Current: "
                        + expense.getStatus());
            }
            expense.setDeptHeadApprovedBy(approverName);
            expense.setDeptHeadApprovedAt(LocalDateTime.now());
            expense.setApprovalRemarks(remarks);
            expense.setStatus("DEPT_HEAD_APPROVED");
        } else if ("FINANCE_MANAGER".equals(role)) {
            if (!"DEPT_HEAD_APPROVED".equals(expense.getStatus())) {
                throw new IllegalArgumentException("Finance Manager can only approve after Department Head approval. Current: "
                        + expense.getStatus());
            }
            expense.setFinanceApprovedBy(approverName);
            expense.setFinanceApprovedAt(LocalDateTime.now());
            expense.setApprovalRemarks(remarks);
            expense.setStatus("FINANCE_APPROVED");
        } else {
            throw new IllegalArgumentException("Invalid role: " + role + ". Use DEPARTMENT_HEAD or FINANCE_MANAGER");
        }

        return expenseRepository.save(expense);
    }

    /** Step 5: Expense Execution. */
    @Transactional
    public AdminExpense executeExpense(Long id, Map<String, Object> body) {
        AdminExpense expense = getExpenseById(id);

        boolean approvedWithinDeptLimit = "DEPT_HEAD_APPROVED".equals(expense.getStatus())
                && expense.getAmount().compareTo(deptHeadLimit) <= 0;
        boolean fullyApproved = "FINANCE_APPROVED".equals(expense.getStatus());

        if (!approvedWithinDeptLimit && !fullyApproved) {
            throw new IllegalArgumentException("Expense is not ready for execution. Amounts above " + deptHeadLimit
                    + " require Finance Manager approval. Current status: " + expense.getStatus());
        }

        expense.setExecutionNotes(getRequiredString(body, "executionNotes"));
        expense.setExecutedAt(LocalDateTime.now());
        expense.setStatus("EXECUTED");
        return expenseRepository.save(expense);
    }

    /** Step 6: Finance Verification (moves EXECUTED -> FINANCE_VERIFIED & updates ledger). */
    @Transactional
    public AdminExpense verifyFinance(Long id, Map<String, Object> body) {
        AdminExpense expense = getExpenseById(id);
        if (!"EXECUTED".equals(expense.getStatus())) {
            throw new IllegalArgumentException("Finance verification requires status EXECUTED. Current: "
                    + expense.getStatus());
        }

        String verifiedBy = getRequiredString(body, "verifiedBy");
        Boolean verified = body.get("verified") instanceof Boolean b ? b : Boolean.parseBoolean(String.valueOf(body.get("verified")));
        String remarks = body.get("remarks") != null ? String.valueOf(body.get("remarks")) : null;

        expense.setFinanceVerificationRemarks(remarks);
        if (Boolean.TRUE.equals(verified)) {
            expense.setFinanceVerifiedBy(verifiedBy);
            expense.setFinanceVerifiedAt(LocalDateTime.now());
            expense.setStatus("FINANCE_VERIFIED");
            AdminExpense saved = expenseRepository.save(expense);

            ledgerService.recordEntry(saved, "EXPENDITURE",
                    saved.getAmount(), BigDecimal.ZERO, LocalDate.now(),
                    "Expenditure booked for " + saved.getTitle(), saved.getExpenseCode());
            ledgerService.recordEntry(saved, "PAYABLE",
                    BigDecimal.ZERO, saved.getAmount(), LocalDate.now(),
                    "Payable created for " + saved.getTitle(), saved.getExpenseCode());
            return saved;
        }
        return expenseRepository.save(expense);
    }

    /** Step 7 & Step 8: Payment Processing and Ledger / Budget Update. */
    @Transactional
    public AdminExpense processPayment(Long id, PaymentRecord request) {
        AdminExpense expense = getExpenseById(id);
        if (!"FINANCE_VERIFIED".equals(expense.getStatus())) {
            throw new IllegalArgumentException("Payment can only be processed after finance verification. Current: "
                    + expense.getStatus());
        }
        if (request.getPaymentMode() == null || request.getPaymentMode().isBlank()
                || request.getPaymentReference() == null || request.getPaymentReference().isBlank()
                || request.getPaymentDate() == null
                || request.getPaidBy() == null || request.getPaidBy().isBlank()) {
            throw new IllegalArgumentException("paymentMode, paymentReference, paymentDate, and paidBy are required");
        }
        String mode = request.getPaymentMode().toUpperCase();
        if (!VALID_PAYMENT_MODES.contains(mode)) {
            throw new IllegalArgumentException("Invalid paymentMode: " + mode + ". Use BANK, CASH, UPI, or CHEQUE");
        }
        if (paymentRepository.existsByPaymentReference(request.getPaymentReference())) {
            throw new IllegalArgumentException("Payment reference already exists: " + request.getPaymentReference());
        }

        request.setId(null);
        request.setExpense(expense);
        request.setPaymentMode(mode);
        request.setPaidAmount(expense.getAmount());
        PaymentRecord savedPayment = paymentRepository.save(request);

        expense.setPayment(savedPayment);
        expense.setStatus("PAID");
        AdminExpense savedExpense = expenseRepository.save(expense);

        DepartmentBudget budget = budgetService.getBudgetByYear(savedExpense.getExpenseDate().getYear());
        BigDecimal newReserved = budget.getReservedAmount().subtract(savedExpense.getAmount());
        if (newReserved.compareTo(BigDecimal.ZERO) < 0) {
            newReserved = BigDecimal.ZERO;
        }
        budget.setReservedAmount(newReserved);
        budget.setSpentAmount(budget.getSpentAmount().add(savedExpense.getAmount()));
        budgetRepository.save(budget);

        ledgerService.recordEntry(savedExpense, "PAYMENT",
                savedExpense.getAmount(), BigDecimal.ZERO, savedPayment.getPaymentDate(),
                "Payment settled via " + savedPayment.getPaymentMode() + " for " + savedExpense.getTitle(),
                savedPayment.getPaymentReference());

        return savedExpense;
    }

    @Transactional
    public void deleteExpense(Long id) {
        AdminExpense expense = getExpenseById(id);
        if (!"INITIATED".equals(expense.getStatus())
                && !"BUDGET_EXCEEDED".equals(expense.getStatus())
                && !"REJECTED".equals(expense.getStatus())) {
            throw new IllegalArgumentException("Only INITIATED, BUDGET_EXCEEDED, or REJECTED expenses can be deleted.");
        }
        expenseRepository.delete(expense);
    }

    private void releaseReservedBudget(AdminExpense expense) {
        if (!expense.isBudgetVerified()) {
            return;
        }
        DepartmentBudget budget = budgetService.getBudgetByYear(expense.getExpenseDate().getYear());
        BigDecimal newReserved = budget.getReservedAmount().subtract(expense.getAmount());
        if (newReserved.compareTo(BigDecimal.ZERO) < 0) {
            newReserved = BigDecimal.ZERO;
        }
        budget.setReservedAmount(newReserved);
        budgetRepository.save(budget);
    }

    private String getRequiredString(Map<String, Object> body, String key) {
        Object value = body != null ? body.get(key) : null;
        if (value == null || String.valueOf(value).isBlank()) {
            throw new IllegalArgumentException(key + " is required");
        }
        return String.valueOf(value);
    }

    private String generateExpenseCode(int year) {
        return "ADM-" + year + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private static Map<String, String> categoryInfo(String code, String displayName, String dept, String examples) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("code", code);
        map.put("displayName", displayName);
        map.put("responsibleDepartment", dept);
        map.put("examples", examples);
        return map;
    }
}
