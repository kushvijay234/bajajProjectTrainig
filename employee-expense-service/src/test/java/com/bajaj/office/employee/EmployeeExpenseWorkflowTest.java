package com.bajaj.office.employee;

import com.bajaj.office.employee.entity.ClaimPayment;
import com.bajaj.office.employee.entity.EmployeeExpenseClaim;
import com.bajaj.office.employee.service.EmployeeClaimService;
import com.bajaj.office.employee.service.ReportService;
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
class EmployeeExpenseWorkflowTest {

    @Autowired
    private EmployeeClaimService claimService;

    @Autowired
    private ReportService reportService;

    @Test
    void testFullReimbursementWorkflowAndReports() {
        // Step 1: Submit claim
        EmployeeExpenseClaim req = new EmployeeExpenseClaim();
        req.setEmployeeId("EMP-201");
        req.setEmployeeName("Vijay Kumar");
        req.setCategory("OFFICIAL_TRAVEL");
        req.setTitle("Pune to Delhi Flight");
        req.setBusinessPurpose("Annual client architecture workshop");
        req.setAmount(new BigDecimal("14500.00"));
        req.setExpenseDate(LocalDate.of(2026, 12, 15));

        EmployeeExpenseClaim submitted = claimService.submitClaim(req);
        assertEquals("SUBMITTED", submitted.getStatus());

        // Step 2a: HR approval
        EmployeeExpenseClaim hrApproved = claimService.approveByHr(submitted.getId(), Map.of(
                "approvedBy", "Anjali Mehta",
                "approved", true,
                "remarks", "HR policy verified"
        ));
        assertEquals("HR_APPROVED", hrApproved.getStatus());

        // Finance Head cannot approve before Admin approves
        assertThrows(IllegalArgumentException.class, () -> claimService.approveClaim(submitted.getId(), Map.of(
                "approvedBy", "Sandeep Kulkarni",
                "approved", true,
                "remarks", "Too early"
        )));

        // Step 2b: Admin approval
        EmployeeExpenseClaim hrAdminApproved = claimService.approveByAdmin(submitted.getId(), Map.of(
                "approvedBy", "Priya Sharma",
                "approved", true,
                "remarks", "Admin verified"
        ));
        assertEquals("HR_ADMIN_APPROVED", hrAdminApproved.getStatus());

        // Step 3: Finance Head final approval
        EmployeeExpenseClaim approved = claimService.approveClaim(submitted.getId(), Map.of(
                "approvedBy", "Sandeep Kulkarni",
                "approved", true,
                "remarks", "Approved"
        ));
        assertEquals("APPROVED", approved.getStatus());

        // Step 4: Finance Head payment processing
        ClaimPayment payment = new ClaimPayment();
        payment.setPaymentMode("BANK");
        payment.setPaymentReference("NEFT-EMP-TEST-01");
        payment.setPaymentDate(LocalDate.of(2026, 12, 18));
        payment.setPaidBy("Sandeep Kulkarni");
        EmployeeExpenseClaim paid = claimService.payClaim(submitted.getId(), payment);
        assertEquals("PAID", paid.getStatus());

        // Verify reports
        Map<String, Object> monthly = reportService.getMonthlyReport(2026, 12);
        assertEquals(new BigDecimal("14500.00"), monthly.get("totalPaidAmount"));

        Map<String, Object> empReport = reportService.getEmployeeReport("EMP-201", 2026);
        assertEquals(new BigDecimal("14500.00"), empReport.get("totalPaidAmount"));

        Map<String, Object> yearly = reportService.getYearlyReport(2026);
        assertEquals(new BigDecimal("14500.00"), yearly.get("totalPaidAmount"));
    }

    @Test
    void testMobileInternetClaimRejectionAndInvalidCategory() {
        EmployeeExpenseClaim bad = new EmployeeExpenseClaim();
        bad.setEmployeeId("EMP-202");
        bad.setEmployeeName("Sneha");
        bad.setCategory("INVALID_CATEGORY");
        bad.setTitle("Bad");
        bad.setBusinessPurpose("Bad");
        bad.setAmount(new BigDecimal("500.00"));
        bad.setExpenseDate(LocalDate.of(2026, 12, 10));
        assertThrows(IllegalArgumentException.class, () -> claimService.submitClaim(bad));

        EmployeeExpenseClaim req = new EmployeeExpenseClaim();
        req.setEmployeeId("EMP-202");
        req.setEmployeeName("Sneha");
        req.setCategory("MOBILE_INTERNET");
        req.setTitle("December Internet");
        req.setBusinessPurpose("Work from home broadband");
        req.setAmount(new BigDecimal("1200.00"));
        req.setExpenseDate(LocalDate.of(2026, 12, 20));
        EmployeeExpenseClaim created = claimService.submitClaim(req);

        EmployeeExpenseClaim rejected = claimService.verifyByManager(created.getId(), Map.of(
                "verifiedBy", "Vikram Joshi",
                "verified", false,
                "remarks", "Exceeds monthly cap"
        ));
        assertEquals("REJECTED", rejected.getStatus());
        assertEquals("Exceeds monthly cap", rejected.getRejectionReason());
    }
}
