package com.bajaj.office.finance.controller;

import com.bajaj.office.finance.entity.ApprovalAuditLog;
import com.bajaj.office.finance.entity.FinanceBill;
import com.bajaj.office.finance.service.AuditLogService;
import com.bajaj.office.finance.service.FinanceBillService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/finance/bills")
@Tag(name = "Finance Bills & Approvals", description = "Central bill approval, rejection, bulk approval, and payment across EMPLOYEE, HR, and ADMIN")
public class FinanceBillController {

    private final FinanceBillService billService;
    private final AuditLogService auditLogService;

    public FinanceBillController(FinanceBillService billService, AuditLogService auditLogService) {
        this.billService = billService;
        this.auditLogService = auditLogService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Submit a bill from EMPLOYEE, HR, or ADMIN module")
    public FinanceBill submitBill(@RequestBody FinanceBill request) {
        return billService.submitBill(request);
    }

    @GetMapping
    @Operation(summary = "List or filter bills across all departments")
    public List<FinanceBill> getAllBills(
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        return billService.getAllBills(department, status, category, year, month);
    }

    @GetMapping("/pending")
    @Operation(summary = "List all bills awaiting Finance Head approval")
    public List<FinanceBill> getPendingBills() {
        return billService.getPendingBills();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get bill details by ID")
    public FinanceBill getBillById(@PathVariable Long id) {
        return billService.getBillById(id);
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Finance Head approves a pending bill")
    public FinanceBill approveBill(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return billService.approveBill(id, request);
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Finance Head rejects a pending bill with reason")
    public FinanceBill rejectBill(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return billService.rejectBill(id, request);
    }

    @PostMapping("/bulk-approve")
    @Operation(summary = "Finance Head approves multiple pending bills in one request")
    public List<FinanceBill> bulkApproveBills(@RequestBody Map<String, Object> request) {
        return billService.bulkApproveBills(request);
    }

    @PostMapping("/{id}/pay")
    @Operation(summary = "Mark an approved bill as PAID and update department budget")
    public FinanceBill payBill(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return billService.payBill(id, request);
    }

    @GetMapping("/{id}/audit-logs")
    @Operation(summary = "View approval and payment history for a bill")
    public List<ApprovalAuditLog> getBillAuditLogs(@PathVariable Long id) {
        billService.getBillById(id);
        return auditLogService.getLogsByBill(id);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a PENDING_APPROVAL or REJECTED bill")
    public String deleteBill(@PathVariable Long id) {
        billService.deleteBill(id);
        return "Bill deleted successfully";
    }
}
