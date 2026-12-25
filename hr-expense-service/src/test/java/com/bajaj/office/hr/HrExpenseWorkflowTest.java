package com.bajaj.office.hr;

import com.bajaj.office.hr.entity.HrExpense;
import com.bajaj.office.hr.entity.HrPayment;
import com.bajaj.office.hr.service.HrExpenseService;
import com.bajaj.office.hr.service.ReportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class HrExpenseWorkflowTest {

    @Autowired
    private HrExpenseService expenseService;

    @Autowired
    private ReportService reportService;

    @Test
    void testFullHrExpenseLifecycleAndReports() {
        HrExpense req = new HrExpense();
        req.setTitle("Q4 Leadership Workshop");
        req.setPurpose("Soft skills and management training");
        req.setCategory("TRAINING_DEVELOPMENT");
        req.setEventOrProgramName("Leadership Summit");
        req.setEmployeeCount(30);
        req.setAmount(new BigDecimal("45000.00"));
        req.setExpenseDate(LocalDate.of(2026, 12, 15));
        req.setRequestedBy("Anjali Mehta");

        HrExpense created = expenseService.createExpense(req);
        assertEquals("INITIATED", created.getStatus());

        HrExpense approved = expenseService.approveExpense(created.getId(), Map.of(
                "approvedBy", "Kavita Rao",
                "approved", true,
                "remarks", "Approved"
        ));
        assertEquals("HR_HEAD_APPROVED", approved.getStatus());

        HrExpense verified = expenseService.verifyByFinance(created.getId(), Map.of(
                "verifiedBy", "Meera Iyer",
                "verified", true,
                "remarks", "Within L&D budget"
        ));
        assertEquals("FINANCE_VERIFIED", verified.getStatus());

        HrPayment payment = new HrPayment();
        payment.setPaymentMode("BANK");
        payment.setPaymentReference("NEFT-HR-TEST-01");
        payment.setPaymentDate(LocalDate.of(2026, 12, 18));
        payment.setPaidBy("Meera Iyer");
        HrExpense paid = expenseService.payExpense(created.getId(), payment);
        assertEquals("PAID", paid.getStatus());

        Map<String, Object> monthly = reportService.getMonthlyReport(2026, 12);
        assertEquals(new BigDecimal("45000.00"), monthly.get("totalPaidAmount"));
    }

    @Test
    void testInvalidCategoryAndRejection() {
        HrExpense bad = new HrExpense();
        bad.setTitle("Bad");
        bad.setPurpose("Bad");
        bad.setCategory("WRONG_CAT");
        bad.setAmount(new BigDecimal("1000.00"));
        bad.setExpenseDate(LocalDate.of(2026, 12, 10));
        bad.setRequestedBy("Anjali");
        assertThrows(IllegalArgumentException.class, () -> expenseService.createExpense(bad));

        HrExpense req = new HrExpense();
        req.setTitle("Team Gift Vouchers");
        req.setPurpose("Recognition awards");
        req.setCategory("RECOGNITION_REWARDS");
        req.setAmount(new BigDecimal("10000.00"));
        req.setExpenseDate(LocalDate.of(2026, 12, 20));
        req.setRequestedBy("Riya");
        HrExpense created = expenseService.createExpense(req);

        HrExpense rejected = expenseService.approveExpense(created.getId(), Map.of(
                "approvedBy", "Kavita Rao",
                "approved", false,
                "remarks", "Deferred to next quarter"
        ));
        assertEquals("REJECTED", rejected.getStatus());
        assertEquals("Deferred to next quarter", rejected.getRejectionReason());
    }
}
