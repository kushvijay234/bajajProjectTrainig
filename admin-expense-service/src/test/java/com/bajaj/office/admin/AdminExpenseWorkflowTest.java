package com.bajaj.office.admin;

import com.bajaj.office.admin.entity.AdminExpense;
import com.bajaj.office.admin.entity.DepartmentBudget;
import com.bajaj.office.admin.entity.LedgerEntry;
import com.bajaj.office.admin.entity.PaymentRecord;
import com.bajaj.office.admin.service.AdminExpenseService;
import com.bajaj.office.admin.service.BudgetService;
import com.bajaj.office.admin.service.LedgerService;
import com.bajaj.office.admin.service.ReportService;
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
class AdminExpenseWorkflowTest {

    @Autowired
    private BudgetService budgetService;

    @Autowired
    private AdminExpenseService expenseService;

    @Autowired
    private LedgerService ledgerService;

    @Autowired
    private ReportService reportService;

    @Test
    void testSmallExpenseLifecycleWithinDeptHeadLimit() {
        DepartmentBudget budget = new DepartmentBudget();
        budget.setBudgetYear(2026);
        budget.setAllocatedAmount(new BigDecimal("2500000.00"));
        budgetService.createBudget(budget);

        AdminExpense req = new AdminExpense();
        req.setTitle("Office Cleaning Consumables");
        req.setPurpose("Sanitizers, tissue rolls, floor cleaners");
        req.setCategory("HOUSEKEEPING");
        req.setAmount(new BigDecimal("15000.00"));
        req.setExpenseDate(LocalDate.of(2026, 12, 19));
        req.setRequestedBy("Test Admin");

        AdminExpense created = expenseService.createExpense(req);
        assertEquals("INITIATED", created.getStatus());

        AdminExpense verified = expenseService.verifyBudget(created.getId());
        assertEquals("BUDGET_VERIFIED", verified.getStatus());
        assertTrue(verified.isBudgetVerified());

        AdminExpense approved = expenseService.approveExpense(created.getId(), Map.of(
                "approverName", "Dept Head",
                "role", "DEPARTMENT_HEAD",
                "approved", true,
                "remarks", "OK"
        ));
        assertEquals("DEPT_HEAD_APPROVED", approved.getStatus());

        AdminExpense executed = expenseService.executeExpense(created.getId(), Map.of(
                "executionNotes", "Items delivered"
        ));
        assertEquals("EXECUTED", executed.getStatus());

        AdminExpense finVerified = expenseService.verifyFinance(created.getId(), Map.of(
                "verifiedBy", "Finance Lead",
                "verified", true
        ));
        assertEquals("FINANCE_VERIFIED", finVerified.getStatus());

        PaymentRecord pay = new PaymentRecord();
        pay.setPaymentMode("UPI");
        pay.setPaymentReference("UPI-TEST-9991");
        pay.setPaymentDate(LocalDate.of(2026, 12, 20));
        pay.setPaidBy("Finance Lead");
        AdminExpense paid = expenseService.processPayment(created.getId(), pay);
        assertEquals("PAID", paid.getStatus());

        List<LedgerEntry> entries = ledgerService.getLedgerEntries(created.getId(), null);
        assertEquals(3, entries.size());

        Map<String, Object> monthly = reportService.getMonthlyReport(2026, 12);
        assertEquals(new BigDecimal("15000.00"), monthly.get("totalPaidAmount"));
    }

    @Test
    void testHighValueExpenseRequiresFinanceApproval() {
        DepartmentBudget budget = new DepartmentBudget();
        budget.setBudgetYear(2026);
        budget.setAllocatedAmount(new BigDecimal("2500000.00"));
        budgetService.createBudget(budget);

        AdminExpense req = new AdminExpense();
        req.setTitle("Annual Security Contract Advance");
        req.setPurpose("24x7 office guard services");
        req.setCategory("SECURITY");
        req.setAmount(new BigDecimal("95000.00"));
        req.setExpenseDate(LocalDate.of(2026, 12, 10));
        req.setRequestedBy("Test Admin");

        AdminExpense created = expenseService.createExpense(req);
        expenseService.verifyBudget(created.getId());

        expenseService.approveExpense(created.getId(), Map.of(
                "approverName", "Dept Head",
                "role", "DEPARTMENT_HEAD",
                "approved", true
        ));

        Map<String, Object> exec = Map.of("executionNotes", "Trying to execute without finance approval");
        assertThrows(IllegalArgumentException.class, () -> expenseService.executeExpense(created.getId(), exec));

        AdminExpense finApproved = expenseService.approveExpense(created.getId(), Map.of(
                "approverName", "Finance Manager",
                "role", "FINANCE_MANAGER",
                "approved", true
        ));
        assertEquals("FINANCE_APPROVED", finApproved.getStatus());

        AdminExpense executed = expenseService.executeExpense(created.getId(), exec);
        assertEquals("EXECUTED", executed.getStatus());
        assertNotNull(budgetService.getBudgetByYear(2026));
    }
}
