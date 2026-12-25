package com.bajaj.office.finance.controller;

import com.bajaj.office.finance.service.SyncService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/finance/sync")
public class SyncController {

    private final SyncService syncService;

    public SyncController(SyncService syncService) {
        this.syncService = syncService;
    }

    /** Pull new expenses from admin-expense-service (port 8083) into Finance Head */
    @PostMapping("/admin")
    public Map<String, Object> syncAdminExpenses() {
        return syncService.syncAdminExpenses();
    }

    /** Pull new claims from employee-expense-service (port 8081) into Finance Head */
    @PostMapping("/employee")
    public Map<String, Object> syncEmployeeClaims() {
        return syncService.syncEmployeeClaims();
    }

    /** Pull new expenses from hr-expense-service (port 8082) into Finance Head */
    @PostMapping("/hr")
    public Map<String, Object> syncHrExpenses() {
        return syncService.syncHrExpenses();
    }
}
