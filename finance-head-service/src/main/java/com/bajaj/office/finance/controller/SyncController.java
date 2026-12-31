package com.bajaj.office.finance.controller;

import com.bajaj.office.finance.service.SyncService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/finance/sync")
@Tag(name = "Cross-Service Sync", description = "Pull expenses from Employee (8081), HR (8082), and Admin (8083) services")
public class SyncController {

    private final SyncService syncService;

    public SyncController(SyncService syncService) {
        this.syncService = syncService;
    }

    @PostMapping("/admin")
    @Operation(summary = "Pull new expenses from admin-expense-service (port 8083)")
    public Map<String, Object> syncAdminExpenses(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        return syncService.syncAdminExpenses(authHeader);
    }

    @PostMapping("/employee")
    @Operation(summary = "Pull new claims from employee-expense-service (port 8081)")
    public Map<String, Object> syncEmployeeClaims(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        return syncService.syncEmployeeClaims(authHeader);
    }

    @PostMapping("/hr")
    @Operation(summary = "Pull new expenses from hr-expense-service (port 8082)")
    public Map<String, Object> syncHrExpenses(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        return syncService.syncHrExpenses(authHeader);
    }
}
