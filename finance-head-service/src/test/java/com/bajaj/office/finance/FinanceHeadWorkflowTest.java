package com.bajaj.office.finance;

import com.bajaj.office.finance.entity.DepartmentBudget;
import com.bajaj.office.finance.entity.FinanceBill;
import com.bajaj.office.finance.service.AuditLogService;
import com.bajaj.office.finance.service.BudgetService;
import com.bajaj.office.finance.service.FinanceBillService;
import com.bajaj.office.finance.service.ReportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class FinanceHeadWorkflowTest {

    @Autowired
    private BudgetService budgetService;

    @Autowired
    private FinanceBillService billService;

    @Autowired
    private AuditLogService auditLogService;

    @Autowired
    private ReportService reportService;

    @Test
    @SuppressWarnings("unchecked")
    void testCrossModuleApprovalPaymentAndConsolidatedReports() {
        createBudget("EMPLOYEE", 2026, "500000.00");
        createBudget("HR", 2026, "1000000.00");
        createBudget("ADMIN", 2026, "2000000.00");

        FinanceBill empBill = submitBill("EMPLOYEE", "EMP-T-01",
                "Client Travel", "TRAVEL", "Rohit", "15000.00", LocalDate.of(2026, 12, 10));
        FinanceBill hrBill = submitBill("HR", "HR-T-01",
                "Java Training", "TRAINING_DEVELOPMENT", "Anjali", "50000.00", LocalDate.of(2026, 12, 12));
        FinanceBill adminBill = submitBill("ADMIN", "ADM-T-01",
                "Office Rent", "OFFICE_RENT", "Priya", "120000.00", LocalDate.of(2026, 12, 5));
        FinanceBill rejectedBill = submitBill("EMPLOYEE", "EMP-T-02",
                "Unapproved Dinner", "EMPLOYEE_EXPENSES", "Karan", "3000.00", LocalDate.of(2026, 12, 15));

        assertEquals(4, billService.getPendingBills().size());

        List<FinanceBill> bulkApproved = billService.bulkApproveBills(Map.of(
                "billIds", List.of(empBill.getId(), hrBill.getId()),
                "financeHeadName", "Finance Head",
                "remarks", "Bulk approved"
        ));
        assertEquals(2, bulkApproved.size());

        assertEquals("APPROVED", billService.approveBill(adminBill.getId(), Map.of(
                "financeHeadName", "Finance Head",
                "remarks", "Lease verified"
        )).getStatus());

        assertEquals("REJECTED", billService.rejectBill(rejectedBill.getId(), Map.of(
                "financeHeadName", "Finance Head",
                "remarks", "Missing business justification"
        )).getStatus());

        payBill(empBill.getId(), "UPI", "UPI-T-001");
        payBill(hrBill.getId(), "BANK", "NEFT-T-002");
        payBill(adminBill.getId(), "CHEQUE", "CHQ-T-003");

        assertEquals(3, auditLogService.getLogsByBill(adminBill.getId()).size());

        assertEquals(new BigDecimal("15000.00"),
                budgetService.getBudgetByDepartmentAndYear("EMPLOYEE", 2026).getSpentAmount());
        assertEquals(new BigDecimal("50000.00"),
                budgetService.getBudgetByDepartmentAndYear("HR", 2026).getSpentAmount());
        assertEquals(new BigDecimal("120000.00"),
                budgetService.getBudgetByDepartmentAndYear("ADMIN", 2026).getSpentAmount());

        Map<String, Object> monthly = reportService.getMonthlyReport(2026, 12);
        assertEquals(new BigDecimal("185000.00"), monthly.get("totalPaidAmount"));
        assertEquals(3, ((List<?>) monthly.get("departmentBreakdown")).size());

        Map<String, Object> yearly = reportService.getYearlyReport(2026);
        assertEquals(new BigDecimal("3500000.00"), yearly.get("totalAllocatedBudget"));
        assertEquals(new BigDecimal("185000.00"), yearly.get("totalSpentAmount"));
        assertEquals(new BigDecimal("185000.00"), ((Map<Integer, BigDecimal>) yearly.get("monthlyPaidTotals")).get(12));

        Map<String, Object> hrReport = reportService.getDepartmentReport("HR", 2026);
        Map<String, Object> hrSummary = (Map<String, Object>) hrReport.get("summary");
        assertEquals(new BigDecimal("50000.00"), hrSummary.get("paidAmount"));

        Map<String, Object> dashboard = reportService.getDashboard(2026);
        assertEquals(4, dashboard.get("totalBills"));
        assertEquals(0L, dashboard.get("pendingApprovalCount"));
        assertEquals(1L, dashboard.get("rejectedCount"));
        assertEquals(3L, dashboard.get("paidCount"));
        assertEquals(new BigDecimal("185000.00"), dashboard.get("totalPaidAmount"));
    }

    private void createBudget(String dept, int year, String amount) {
        DepartmentBudget budget = new DepartmentBudget();
        budget.setDepartment(dept);
        budget.setBudgetYear(year);
        budget.setAllocatedAmount(new BigDecimal(amount));
        budgetService.createBudget(budget);
    }

    private FinanceBill submitBill(String dept, String ref, String title,
                                   String cat, String by, String amt, LocalDate date) {
        FinanceBill bill = new FinanceBill();
        bill.setSourceDepartment(dept);
        bill.setSourceReferenceCode(ref);
        bill.setTitle(title);
        bill.setDescription("Test bill for " + title);
        bill.setCategory(cat);
        bill.setSubmittedBy(by);
        bill.setAmount(new BigDecimal(amt));
        bill.setBillDate(date);
        return billService.submitBill(bill);
    }

    private void payBill(Long id, String mode, String ref) {
        billService.payBill(id, Map.of(
                "paymentMode", mode,
                "paymentReference", ref,
                "paymentDate", "2026-12-20",
                "paidBy", "Finance Head"
        ));
    }
}
