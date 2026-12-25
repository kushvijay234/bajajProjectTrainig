package com.bajaj.office.finance.service;

import com.bajaj.office.finance.entity.FinanceBill;
import com.bajaj.office.finance.repository.FinanceBillRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class FinanceBillService {

    private static final Set<String> VALID_DEPARTMENTS = Set.of("EMPLOYEE", "HR", "ADMIN");
    private static final Set<String> VALID_PAYMENT_MODES = Set.of("BANK", "CASH", "UPI", "CHEQUE");

    private final FinanceBillRepository billRepository;
    private final BudgetService budgetService;
    private final AuditLogService auditLogService;

    public FinanceBillService(FinanceBillRepository billRepository,
                              BudgetService budgetService,
                              AuditLogService auditLogService) {
        this.billRepository = billRepository;
        this.budgetService = budgetService;
        this.auditLogService = auditLogService;
    }

    /** Submit a bill from EMPLOYEE, HR, or ADMIN module for Finance Head approval. */
    @Transactional
    public FinanceBill submitBill(FinanceBill request) {
        return createBillInternal(request, "SUBMITTED", "Submitted for Finance Head approval");
    }

    @Transactional
    public FinanceBill createSyncedBill(FinanceBill request, String syncNote) {
        return createBillInternal(request, "SYNCED", syncNote);
    }

    private FinanceBill createBillInternal(FinanceBill bill, String auditAction, String remarks) {
        if (bill.getSourceDepartment() == null || bill.getSourceDepartment().isBlank()
                || bill.getTitle() == null || bill.getTitle().isBlank()
                || bill.getDescription() == null || bill.getDescription().isBlank()
                || bill.getCategory() == null || bill.getCategory().isBlank()
                || bill.getSubmittedBy() == null || bill.getSubmittedBy().isBlank()
                || bill.getAmount() == null || bill.getAmount().compareTo(BigDecimal.ZERO) <= 0
                || bill.getBillDate() == null) {
            throw new IllegalArgumentException("sourceDepartment, title, description, category, submittedBy, positive amount, and billDate are required");
        }

        String dept = bill.getSourceDepartment().toUpperCase();
        if (!VALID_DEPARTMENTS.contains(dept)) {
            throw new IllegalArgumentException("Invalid sourceDepartment: " + dept + ". Use EMPLOYEE, HR, or ADMIN");
        }

        if (bill.getSourceReferenceCode() != null && !bill.getSourceReferenceCode().isBlank()
                && billRepository.existsBySourceDepartmentAndSourceReferenceCode(dept, bill.getSourceReferenceCode())) {
            throw new IllegalArgumentException("Bill already exists for " + dept
                    + " reference: " + bill.getSourceReferenceCode());
        }

        bill.setId(null);
        bill.setSourceDepartment(dept);
        bill.setCategory(bill.getCategory().toUpperCase());
        bill.setBillCode(generateBillCode(bill.getBillDate().getYear()));
        bill.setStatus("PENDING_APPROVAL");

        FinanceBill saved = billRepository.save(bill);
        auditLogService.log(saved, auditAction, saved.getSubmittedBy(), remarks);
        return saved;
    }

    public List<FinanceBill> getAllBills(String department,
                                         String status,
                                         String category,
                                         Integer year,
                                         Integer month) {
        List<FinanceBill> bills;
        if (year != null && month != null) {
            LocalDate start = LocalDate.of(year, month, 1);
            LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
            bills = billRepository.findByBillDateBetween(start, end);
        } else if (year != null) {
            bills = billRepository.findByBillDateBetween(
                    LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
        } else {
            bills = billRepository.findAll();
        }

        return bills.stream()
                .filter(b -> department == null || department.equalsIgnoreCase(b.getSourceDepartment()))
                .filter(b -> status == null || status.equalsIgnoreCase(b.getStatus()))
                .filter(b -> category == null || category.equalsIgnoreCase(b.getCategory()))
                .toList();
    }

    public List<FinanceBill> getPendingBills() {
        return billRepository.findByStatusOrderByBillDateDescIdDesc("PENDING_APPROVAL");
    }

    public FinanceBill getBillById(Long id) {
        return billRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Bill not found with ID: " + id));
    }

    /** Finance Head approves a pending bill. */
    @Transactional
    public FinanceBill approveBill(Long id, Map<String, Object> body) {
        FinanceBill bill = getBillById(id);
        if (!"PENDING_APPROVAL".equals(bill.getStatus())) {
            throw new IllegalArgumentException("Only PENDING_APPROVAL bills can be approved. Current status: "
                    + bill.getStatus());
        }

        String financeHeadName = getRequiredString(body, "financeHeadName");
        String remarks = body.get("remarks") != null ? String.valueOf(body.get("remarks")) : null;

        bill.setStatus("APPROVED");
        bill.setFinanceHeadName(financeHeadName);
        bill.setApprovedAt(LocalDateTime.now());
        bill.setApprovalRemarks(remarks);

        FinanceBill saved = billRepository.save(bill);
        auditLogService.log(saved, "APPROVED", financeHeadName, remarks);
        return saved;
    }

    /** Finance Head rejects a pending bill. */
    @Transactional
    public FinanceBill rejectBill(Long id, Map<String, Object> body) {
        FinanceBill bill = getBillById(id);
        if (!"PENDING_APPROVAL".equals(bill.getStatus())) {
            throw new IllegalArgumentException("Only PENDING_APPROVAL bills can be rejected. Current status: "
                    + bill.getStatus());
        }

        String financeHeadName = getRequiredString(body, "financeHeadName");
        String remarks = body.get("remarks") != null ? String.valueOf(body.get("remarks")) : "Rejected by Finance Head";

        bill.setStatus("REJECTED");
        bill.setFinanceHeadName(financeHeadName);
        bill.setApprovedAt(LocalDateTime.now());
        bill.setRejectionReason(remarks);

        FinanceBill saved = billRepository.save(bill);
        auditLogService.log(saved, "REJECTED", financeHeadName, remarks);
        return saved;
    }

    /** Finance Head approves multiple pending bills at once. */
    @Transactional
    public List<FinanceBill> bulkApproveBills(Map<String, Object> body) {
        Object rawIds = body != null ? body.get("billIds") : null;
        if (!(rawIds instanceof List<?> idList) || idList.isEmpty()) {
            throw new IllegalArgumentException("billIds list is required");
        }
        String financeHeadName = getRequiredString(body, "financeHeadName");
        String remarks = body.get("remarks") != null ? String.valueOf(body.get("remarks")) : "Bulk approved by Finance Head";

        Map<String, Object> decision = Map.of(
                "financeHeadName", financeHeadName,
                "remarks", remarks
        );

        List<FinanceBill> approvedList = new ArrayList<>();
        for (Object rawId : idList) {
            Long billId = Long.valueOf(String.valueOf(rawId));
            approvedList.add(approveBill(billId, decision));
        }
        return approvedList;
    }

    /** Mark an approved bill as PAID and update the department's spent budget. */
    @Transactional
    public FinanceBill payBill(Long id, Map<String, Object> body) {
        FinanceBill bill = getBillById(id);
        if (!"APPROVED".equals(bill.getStatus())) {
            throw new IllegalArgumentException("Only APPROVED bills can be paid. Current status: " + bill.getStatus());
        }

        String paymentMode = getRequiredString(body, "paymentMode").toUpperCase();
        if (!VALID_PAYMENT_MODES.contains(paymentMode)) {
            throw new IllegalArgumentException("Invalid paymentMode: " + paymentMode + ". Use BANK, CASH, UPI, or CHEQUE");
        }
        String paymentReference = getRequiredString(body, "paymentReference");
        LocalDate paymentDate = LocalDate.parse(getRequiredString(body, "paymentDate"));
        String paidBy = getRequiredString(body, "paidBy");

        if (billRepository.existsByPaymentReference(paymentReference)) {
            throw new IllegalArgumentException("Payment reference already exists: " + paymentReference);
        }

        bill.setStatus("PAID");
        bill.setPaymentMode(paymentMode);
        bill.setPaymentReference(paymentReference);
        bill.setPaymentDate(paymentDate);
        bill.setPaidBy(paidBy);

        FinanceBill saved = billRepository.save(bill);
        budgetService.recordSpendIfBudgetExists(
                saved.getSourceDepartment(), saved.getBillDate().getYear(), saved.getAmount());

        auditLogService.log(saved, "PAID", paidBy,
                "Paid via " + paymentMode + " (Ref: " + paymentReference + ")");
        return saved;
    }

    @Transactional
    public void deleteBill(Long id) {
        FinanceBill bill = getBillById(id);
        if (!"PENDING_APPROVAL".equals(bill.getStatus()) && !"REJECTED".equals(bill.getStatus())) {
            throw new IllegalArgumentException("Only PENDING_APPROVAL or REJECTED bills can be deleted.");
        }
        billRepository.delete(bill);
    }

    private String getRequiredString(Map<String, Object> body, String key) {
        Object value = body != null ? body.get(key) : null;
        if (value == null || String.valueOf(value).isBlank()) {
            throw new IllegalArgumentException(key + " is required");
        }
        return String.valueOf(value);
    }

    private String generateBillCode(int year) {
        return "FIN-" + year + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}
