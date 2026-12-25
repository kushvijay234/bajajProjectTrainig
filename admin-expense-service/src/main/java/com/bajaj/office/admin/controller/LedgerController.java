package com.bajaj.office.admin.controller;

import com.bajaj.office.admin.entity.LedgerEntry;
import com.bajaj.office.admin.service.LedgerService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/ledger")
public class LedgerController {

    private final LedgerService ledgerService;

    public LedgerController(LedgerService ledgerService) {
        this.ledgerService = ledgerService;
    }

    @GetMapping
    public List<LedgerEntry> getLedgerEntries(
            @RequestParam(required = false) Long expenseId,
            @RequestParam(required = false) String entryType) {
        return ledgerService.getLedgerEntries(expenseId, entryType);
    }
}
