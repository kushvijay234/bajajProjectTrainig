package com.bajaj.office.employee.service;

import com.bajaj.office.employee.entity.ClaimPayment;
import com.bajaj.office.employee.entity.EmployeeExpenseClaim;
import com.bajaj.office.employee.repository.ClaimPaymentRepository;
import com.bajaj.office.employee.repository.EmployeeExpenseClaimRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class EmployeeClaimService {

    public static final List<Map<String, String>> EMPLOYEE_CATEGORIES = List.of(
            categoryInfo("OFFICIAL_TRAVEL", "Official Travel", "Official cab, train, flight"),
            categoryInfo("LOCAL_CONVEYANCE", "Local Conveyance", "Auto, metro, fuel, local cab"),
            categoryInfo("FOOD_ACCOMMODATION", "Food and Accommodation", "Official meals, hotel stay"),
            categoryInfo("BUSINESS_MEETING", "Business Meeting Expenses", "Client lunch, coffee, meeting venue"),
            categoryInfo("EMPLOYEE_REIMBURSEMENT", "Employee Reimbursements", "Approved out-of-pocket employee claims"),
            categoryInfo("MOBILE_INTERNET", "Approved Mobile/Internet Expenses", "Official mobile recharge and home broadband")
    );

    private static final Set<String> VALID_CATEGORIES = Set.of(
            "OFFICIAL_TRAVEL",
            "LOCAL_CONVEYANCE",
            "FOOD_ACCOMMODATION",
            "BUSINESS_MEETING",
            "EMPLOYEE_REIMBURSEMENT",
            "MOBILE_INTERNET"
    );

    private static final Set<String> VALID_PAYMENT_MODES = Set.of("BANK", "CASH", "UPI", "CHEQUE");

    private final EmployeeExpenseClaimRepository claimRepository;
    private final ClaimPaymentRepository paymentRepository;

    public EmployeeClaimService(EmployeeExpenseClaimRepository claimRepository,
                                ClaimPaymentRepository paymentRepository) {
        this.claimRepository = claimRepository;
        this.paymentRepository = paymentRepository;
    }

    /** Step 1: Employee submits a reimbursement claim. */
    @Transactional
    public EmployeeExpenseClaim submitClaim(EmployeeExpenseClaim request) {
        if (request.getEmployeeId() == null || request.getEmployeeId().isBlank()
                || request.getEmployeeName() == null || request.getEmployeeName().isBlank()
                || request.getCategory() == null || request.getCategory().isBlank()
                || request.getTitle() == null || request.getTitle().isBlank()
                || request.getBusinessPurpose() == null || request.getBusinessPurpose().isBlank()
                || request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0
                || request.getExpenseDate() == null) {
            throw new IllegalArgumentException(
                    "employeeId, employeeName, category, title, businessPurpose, positive amount, and expenseDate are required");
        }

        String category = request.getCategory().toUpperCase();
        if (!VALID_CATEGORIES.contains(category)) {
            throw new IllegalArgumentException("Invalid category: " + category
                    + ". Valid values: " + VALID_CATEGORIES);
        }

        request.setId(null);
        request.setClaimCode(generateClaimCode(request.getExpenseDate().getYear()));
        request.setCategory(category);
        request.setDepartmentName("EMPLOYEE");
        request.setStatus("SUBMITTED");
        return claimRepository.save(request);
    }

    public List<EmployeeExpenseClaim> getAllClaims(String employeeId,
                                                   String status,
                                                   String category,
                                                   Integer year,
                                                   Integer month) {
        List<EmployeeExpenseClaim> claims;
        if (year != null && month != null) {
            LocalDate start = LocalDate.of(year, month, 1);
            LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
            claims = claimRepository.findByExpenseDateBetween(start, end);
        } else if (year != null) {
            claims = claimRepository.findByExpenseDateBetween(
                    LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
        } else if (employeeId != null && !employeeId.isBlank()) {
            claims = claimRepository.findByEmployeeId(employeeId);
        } else if (status != null && !status.isBlank()) {
            claims = claimRepository.findByStatus(status.toUpperCase());
        } else if (category != null && !category.isBlank()) {
            claims = claimRepository.findByCategory(category.toUpperCase());
        } else {
            claims = claimRepository.findAll();
        }

        return claims.stream()
                .filter(c -> employeeId == null || employeeId.equalsIgnoreCase(c.getEmployeeId()))
                .filter(c -> status == null || status.equalsIgnoreCase(c.getStatus()))
                .filter(c -> category == null || category.equalsIgnoreCase(c.getCategory()))
                .toList();
    }

    public EmployeeExpenseClaim getClaimById(Long id) {
        return claimRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Claim not found with ID: " + id));
    }

    public List<Map<String, String>> getCategories() {
        return EMPLOYEE_CATEGORIES;
    }

    /** Step 2a: HR reviews and approves/rejects an employee claim. */
    @Transactional
    public EmployeeExpenseClaim approveByHr(Long id, Map<String, Object> body) {
        EmployeeExpenseClaim claim = getClaimById(id);
        String status = claim.getStatus();
        if (!"SUBMITTED".equals(status) && !"MANAGER_VERIFIED".equals(status) && !"ADMIN_APPROVED".equals(status)) {
            throw new IllegalArgumentException(
                    "HR approval requires status SUBMITTED, MANAGER_VERIFIED, or ADMIN_APPROVED. Current: " + status);
        }
        if (claim.getHrApprovedBy() != null && !claim.getHrApprovedBy().isBlank()) {
            throw new IllegalArgumentException("This claim has already been approved by HR.");
        }

        String approvedBy = getRequiredString(body, "approvedBy");
        boolean approved = parseBoolean(body.get("approved"), true);
        String remarks = getOptionalString(body, "remarks");

        claim.setHrApprovedBy(approvedBy);
        claim.setHrApprovedAt(LocalDateTime.now());
        claim.setHrRemarks(remarks);

        if (approved) {
            boolean adminAlreadyApproved = "ADMIN_APPROVED".equals(status)
                    || (claim.getAdminApprovedBy() != null && !claim.getAdminApprovedBy().isBlank());
            claim.setStatus(adminAlreadyApproved ? "HR_ADMIN_APPROVED" : "HR_APPROVED");
        } else {
            claim.setStatus("REJECTED");
            claim.setRejectionReason(remarks != null && !remarks.isBlank() ? remarks : "Rejected by HR");
        }
        return claimRepository.save(claim);
    }

    /** Step 2b: Admin reviews and approves/rejects an employee claim. */
    @Transactional
    public EmployeeExpenseClaim approveByAdmin(Long id, Map<String, Object> body) {
        EmployeeExpenseClaim claim = getClaimById(id);
        String status = claim.getStatus();
        if (!"SUBMITTED".equals(status) && !"MANAGER_VERIFIED".equals(status) && !"HR_APPROVED".equals(status)) {
            throw new IllegalArgumentException(
                    "Admin approval requires status SUBMITTED, MANAGER_VERIFIED, or HR_APPROVED. Current: " + status);
        }
        if (claim.getAdminApprovedBy() != null && !claim.getAdminApprovedBy().isBlank()) {
            throw new IllegalArgumentException("This claim has already been approved by Admin.");
        }

        String approvedBy = getRequiredString(body, "approvedBy");
        boolean approved = parseBoolean(body.get("approved"), true);
        String remarks = getOptionalString(body, "remarks");

        claim.setAdminApprovedBy(approvedBy);
        claim.setAdminApprovedAt(LocalDateTime.now());
        claim.setAdminRemarks(remarks);

        if (approved) {
            boolean hrAlreadyApproved = "HR_APPROVED".equals(status)
                    || (claim.getHrApprovedBy() != null && !claim.getHrApprovedBy().isBlank());
            claim.setStatus(hrAlreadyApproved ? "HR_ADMIN_APPROVED" : "ADMIN_APPROVED");
        } else {
            claim.setStatus("REJECTED");
            claim.setRejectionReason(remarks != null && !remarks.isBlank() ? remarks : "Rejected by Admin");
        }
        return claimRepository.save(claim);
    }

    /** Step 2 (legacy): Reporting Manager verifies the business purpose. */
    @Transactional
    public EmployeeExpenseClaim verifyByManager(Long id, Map<String, Object> body) {
        EmployeeExpenseClaim claim = getClaimById(id);
        if (!"SUBMITTED".equals(claim.getStatus())) {
            throw new IllegalArgumentException("Manager verification requires status SUBMITTED. Current: "
                    + claim.getStatus());
        }

        String verifiedBy = getRequiredString(body, "verifiedBy");
        boolean verified = parseBoolean(body.get("verified"), true);
        String remarks = getOptionalString(body, "remarks");

        claim.setManagerVerifiedBy(verifiedBy);
        claim.setManagerVerifiedAt(LocalDateTime.now());
        claim.setManagerRemarks(remarks);

        if (verified) {
            claim.setStatus("MANAGER_VERIFIED");
        } else {
            claim.setStatus("REJECTED");
            claim.setRejectionReason(remarks != null ? remarks : "Rejected by Reporting Manager");
        }
        return claimRepository.save(claim);
    }

    /** Step 3: Finance verifies policy limits and claim amount. */
    @Transactional
    public EmployeeExpenseClaim verifyByFinance(Long id, Map<String, Object> body) {
        EmployeeExpenseClaim claim = getClaimById(id);
        if (!"MANAGER_VERIFIED".equals(claim.getStatus())) {
            throw new IllegalArgumentException("Finance verification requires status MANAGER_VERIFIED. Current: "
                    + claim.getStatus());
        }

        String verifiedBy = getRequiredString(body, "verifiedBy");
        boolean verified = parseBoolean(body.get("verified"), true);
        String remarks = getOptionalString(body, "remarks");

        claim.setFinanceVerifiedBy(verifiedBy);
        claim.setFinanceVerifiedAt(LocalDateTime.now());
        claim.setFinanceRemarks(remarks);

        if (verified) {
            claim.setStatus("FINANCE_VERIFIED");
        } else {
            claim.setStatus("REJECTED");
            claim.setRejectionReason(remarks != null ? remarks : "Rejected during Finance verification");
        }
        return claimRepository.save(claim);
    }

    /** Step 3: Finance Head approves or rejects a claim after HR & Admin approval (or legacy FINANCE_VERIFIED). */
    @Transactional
    public EmployeeExpenseClaim approveClaim(Long id, Map<String, Object> body) {
        EmployeeExpenseClaim claim = getClaimById(id);
        if (!"HR_ADMIN_APPROVED".equals(claim.getStatus()) && !"FINANCE_VERIFIED".equals(claim.getStatus())) {
            throw new IllegalArgumentException(
                    "Finance Head approval requires both HR and Admin approval (HR_ADMIN_APPROVED). Current: "
                            + claim.getStatus());
        }

        String approvedBy = getRequiredString(body, "approvedBy");
        boolean approved = parseBoolean(body.get("approved"), true);
        String remarks = getOptionalString(body, "remarks");

        claim.setApprovedBy(approvedBy);
        claim.setApprovedAt(LocalDateTime.now());
        claim.setApprovalRemarks(remarks);

        if (approved) {
            claim.setStatus("APPROVED");
        } else {
            claim.setStatus("REJECTED");
            claim.setRejectionReason(remarks != null && !remarks.isBlank() ? remarks : "Rejected by Finance Head");
        }
        return claimRepository.save(claim);
    }

    /** Step 5: Finance processes reimbursement payment. */
    @Transactional
    public EmployeeExpenseClaim payClaim(Long id, ClaimPayment request) {
        EmployeeExpenseClaim claim = getClaimById(id);
        if (!"APPROVED".equals(claim.getStatus())) {
            throw new IllegalArgumentException("Payment requires status APPROVED. Current: "
                    + claim.getStatus());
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
        request.setClaim(claim);
        request.setPaymentMode(mode);
        request.setPaidAmount(claim.getAmount());
        ClaimPayment savedPayment = paymentRepository.save(request);

        claim.setPayment(savedPayment);
        claim.setStatus("PAID");
        return claimRepository.save(claim);
    }

    @Transactional
    public void deleteClaim(Long id) {
        EmployeeExpenseClaim claim = getClaimById(id);
        if (!"SUBMITTED".equals(claim.getStatus()) && !"REJECTED".equals(claim.getStatus())) {
            throw new IllegalArgumentException("Only SUBMITTED or REJECTED claims can be deleted.");
        }
        claimRepository.delete(claim);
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

    private String generateClaimCode(int year) {
        return "EMP-" + year + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private static Map<String, String> categoryInfo(String code, String displayName, String examples) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("code", code);
        map.put("displayName", displayName);
        map.put("responsibleDepartment", "EMPLOYEE");
        map.put("examples", examples);
        return map;
    }
}
