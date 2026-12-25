package com.bajaj.office.hr.service;

import com.bajaj.office.hr.entity.HrExpense;
import com.bajaj.office.hr.entity.HrPayment;
import com.bajaj.office.hr.repository.HrExpenseRepository;
import com.bajaj.office.hr.repository.HrPaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class HrExpenseService {

    public static final List<Map<String, String>> HR_CATEGORIES = List.of(
            categoryInfo("RECRUITMENT", "Recruitment Expenses", "Job portals, recruitment advertisements"),
            categoryInfo("TRAINING_DEVELOPMENT", "Training and Development", "Employee training, certifications"),
            categoryInfo("EMPLOYEE_WELFARE", "Employee Welfare", "Employee health, support, welfare programs"),
            categoryInfo("EMPLOYEE_ENGAGEMENT", "Employee Engagement Activities", "Team outings, celebrations, events"),
            categoryInfo("EMPLOYEE_ONBOARDING", "Onboarding Expenses", "Joining kits, onboarding activities"),
            categoryInfo("PAYROLL_ADMINISTRATION", "Payroll Administration", "Payroll processing expenses"),
            categoryInfo("RECOGNITION_REWARDS", "Employee Recognition and Rewards", "Awards, certificates, incentive gifts")
    );

    private static final Set<String> VALID_CATEGORIES = Set.of(
            "RECRUITMENT",
            "TRAINING_DEVELOPMENT",
            "EMPLOYEE_WELFARE",
            "EMPLOYEE_ENGAGEMENT",
            "EMPLOYEE_ONBOARDING",
            "PAYROLL_ADMINISTRATION",
            "RECOGNITION_REWARDS"
    );

    private static final Set<String> VALID_PAYMENT_MODES = Set.of("BANK", "CASH", "UPI", "CHEQUE");

    private final HrExpenseRepository expenseRepository;
    private final HrPaymentRepository paymentRepository;

    public HrExpenseService(HrExpenseRepository expenseRepository, HrPaymentRepository paymentRepository) {
        this.expenseRepository = expenseRepository;
        this.paymentRepository = paymentRepository;
    }

    /** Step 1: Initiate an HR department expense. */
    @Transactional
    public HrExpense createExpense(HrExpense request) {
        if (request.getTitle() == null || request.getTitle().isBlank()
                || request.getPurpose() == null || request.getPurpose().isBlank()
                || request.getCategory() == null || request.getCategory().isBlank()
                || request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0
                || request.getExpenseDate() == null
                || request.getRequestedBy() == null || request.getRequestedBy().isBlank()) {
            throw new IllegalArgumentException(
                    "title, purpose, category, positive amount, expenseDate, and requestedBy are required");
        }

        String category = request.getCategory().toUpperCase();
        if (!VALID_CATEGORIES.contains(category)) {
            throw new IllegalArgumentException("Invalid category: " + category
                    + ". Valid values: " + VALID_CATEGORIES);
        }

        request.setId(null);
        request.setExpenseCode(generateExpenseCode(request.getExpenseDate().getYear()));
        request.setCategory(category);
        request.setDepartmentName("HR");
        request.setStatus("INITIATED");
        return expenseRepository.save(request);
    }

    public List<HrExpense> getAllExpenses(String status, String category, Integer year, Integer month) {
        List<HrExpense> expenses;
        if (year != null && month != null) {
            LocalDate start = LocalDate.of(year, month, 1);
            LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
            expenses = expenseRepository.findByExpenseDateBetween(start, end);
        } else if (year != null) {
            expenses = expenseRepository.findByExpenseDateBetween(
                    LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
        } else if (status != null && !status.isBlank()) {
            expenses = expenseRepository.findByStatus(status.toUpperCase());
        } else if (category != null && !category.isBlank()) {
            expenses = expenseRepository.findByCategory(category.toUpperCase());
        } else {
            expenses = expenseRepository.findAll();
        }

        return expenses.stream()
                .filter(e -> status == null || status.equalsIgnoreCase(e.getStatus()))
                .filter(e -> category == null || category.equalsIgnoreCase(e.getCategory()))
                .toList();
    }

    public HrExpense getExpenseById(Long id) {
        return expenseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("HR expense not found with ID: " + id));
    }

    public List<Map<String, String>> getCategories() {
        return HR_CATEGORIES;
    }

    /** Step 2: HR Head approves or rejects the expense. */
    @Transactional
    public HrExpense approveExpense(Long id, Map<String, Object> body) {
        HrExpense expense = getExpenseById(id);
        if (!"INITIATED".equals(expense.getStatus())) {
            throw new IllegalArgumentException("Approval requires status INITIATED. Current: "
                    + expense.getStatus());
        }

        String approvedBy = getRequiredString(body, "approvedBy");
        boolean approved = parseBoolean(body.get("approved"), true);
        String remarks = getOptionalString(body, "remarks");

        expense.setHrHeadApprovedBy(approvedBy);
        expense.setHrHeadApprovedAt(LocalDateTime.now());
        expense.setApprovalRemarks(remarks);

        if (approved) {
            expense.setStatus("HR_HEAD_APPROVED");
        } else {
            expense.setStatus("REJECTED");
            expense.setRejectionReason(remarks != null ? remarks : "Rejected by HR Head");
        }
        return expenseRepository.save(expense);
    }

    /** Step 3: Finance verifies the approved HR expense. */
    @Transactional
    public HrExpense verifyByFinance(Long id, Map<String, Object> body) {
        HrExpense expense = getExpenseById(id);
        if (!"HR_HEAD_APPROVED".equals(expense.getStatus())) {
            throw new IllegalArgumentException("Finance verification requires status HR_HEAD_APPROVED. Current: "
                    + expense.getStatus());
        }

        String verifiedBy = getRequiredString(body, "verifiedBy");
        boolean verified = parseBoolean(body.get("verified"), true);
        String remarks = getOptionalString(body, "remarks");

        expense.setFinanceVerifiedBy(verifiedBy);
        expense.setFinanceVerifiedAt(LocalDateTime.now());
        expense.setFinanceRemarks(remarks);

        if (verified) {
            expense.setStatus("FINANCE_VERIFIED");
        } else {
            expense.setStatus("REJECTED");
            expense.setRejectionReason(remarks != null ? remarks : "Rejected during Finance verification");
        }
        return expenseRepository.save(expense);
    }

    /** Step 4: Record payment for verified HR expense. */
    @Transactional
    public HrExpense payExpense(Long id, HrPayment request) {
        HrExpense expense = getExpenseById(id);
        if (!"FINANCE_VERIFIED".equals(expense.getStatus())) {
            throw new IllegalArgumentException("Payment requires status FINANCE_VERIFIED. Current: "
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
        HrPayment savedPayment = paymentRepository.save(request);

        expense.setPayment(savedPayment);
        expense.setStatus("PAID");
        return expenseRepository.save(expense);
    }

    @Transactional
    public void deleteExpense(Long id) {
        HrExpense expense = getExpenseById(id);
        if (!"INITIATED".equals(expense.getStatus()) && !"REJECTED".equals(expense.getStatus())) {
            throw new IllegalArgumentException("Only INITIATED or REJECTED HR expenses can be deleted.");
        }
        expenseRepository.delete(expense);
    }

    private String getRequiredString(Map<String, Object> body, String key) {
        Object value = body != null ? body.get(key) : null;
        if (value == null || String.valueOf(value).isBlank()) {
            throw new IllegalArgumentException(key + " is required");
        }
        return String.valueOf(value);
    }

    private String getOptionalString(Map<String, Object> body, String key) {
        Object value = body != null ? body.get(key) : null;
        return value != null ? String.valueOf(value) : null;
    }

    private boolean parseBoolean(Object value, boolean defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        return value instanceof Boolean b ? b : Boolean.parseBoolean(String.valueOf(value));
    }

    private String generateExpenseCode(int year) {
        return "HR-" + year + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private static Map<String, String> categoryInfo(String code, String displayName, String examples) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("code", code);
        map.put("displayName", displayName);
        map.put("responsibleDepartment", "HR");
        map.put("examples", examples);
        return map;
    }
}
