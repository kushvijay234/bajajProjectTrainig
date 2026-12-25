package com.bajaj.office.finance.controller;

import com.bajaj.office.finance.entity.ApprovalAuditLog;
import com.bajaj.office.finance.entity.FinanceBill;
import com.bajaj.office.finance.service.AuditLogService;
import com.bajaj.office.finance.service.FinanceBillService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/finance/bills")
public class FinanceBillController {

    private final FinanceBillService billService;
    private final AuditLogService auditLogService;

    public FinanceBillController(FinanceBillService billService, AuditLogService auditLogService) {
        this.billService = billService;
        this.auditLogService = auditLogService;
    }

    /** Submit a bill from EMPLOYEE, HR, or ADMIN module */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FinanceBill submitBill(@RequestBody FinanceBill request) {
        return billService.submitBill(request);
    }

    /** List all bills with optional filters */
    @GetMapping
    public List<FinanceBill> getAllBills(
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        return billService.getAllBills(department, status, category, year, month);
    }

    /** View all bills waiting for Finance Head approval */
    @GetMapping("/pending")
    public List<FinanceBill> getPendingBills() {
        return billService.getPendingBills();
    }

    /** View a single bill by ID */
    @GetMapping("/{id}")
    public FinanceBill getBillById(@PathVariable Long id) {
        return billService.getBillById(id);
    }

    /** Finance Head approves a bill */
    @PostMapping("/{id}/approve")
    public FinanceBill approveBill(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return billService.approveBill(id, request);
    }

    /** Finance Head rejects a bill */
    @PostMapping("/{id}/reject")
    public FinanceBill rejectBill(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return billService.rejectBill(id, request);
    }

    /** Finance Head approves multiple pending bills in one request */
    @PostMapping("/bulk-approve")
    public List<FinanceBill> bulkApproveBills(@RequestBody Map<String, Object> request) {
        return billService.bulkApproveBills(request);
    }

    /** Mark an approved bill as PAID and update department budget */
    @PostMapping("/{id}/pay")
    public FinanceBill payBill(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return billService.payBill(id, request);
    }

    /** View full approval/payment history for a bill */
    @GetMapping("/{id}/audit-logs")
    public List<ApprovalAuditLog> getBillAuditLogs(@PathVariable Long id) {
        billService.getBillById(id);
        return auditLogService.getLogsByBill(id);
    }

    /** Delete a PENDING_APPROVAL or REJECTED bill */
    @DeleteMapping("/{id}")
    public String deleteBill(@PathVariable Long id) {
        billService.deleteBill(id);
        return "Bill deleted successfully";
    }
}
