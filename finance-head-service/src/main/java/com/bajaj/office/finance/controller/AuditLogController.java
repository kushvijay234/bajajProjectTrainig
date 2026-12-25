package com.bajaj.office.finance.controller;

import com.bajaj.office.finance.entity.ApprovalAuditLog;
import com.bajaj.office.finance.service.AuditLogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/finance/audit-logs")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public List<ApprovalAuditLog> getAllLogs(
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String action) {
        return auditLogService.getAllLogs(department, action);
    }
}
