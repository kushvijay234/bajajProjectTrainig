package com.bajaj.office.admin.service;

import com.bajaj.office.admin.entity.AdminExpense;
import com.bajaj.office.admin.entity.LedgerEntry;
import com.bajaj.office.admin.repository.LedgerEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class LedgerService {

    private final LedgerEntryRepository ledgerEntryRepository;

    public LedgerService(LedgerEntryRepository ledgerEntryRepository) {
        this.ledgerEntryRepository = ledgerEntryRepository;
    }

    @Transactional
    public void recordEntry(AdminExpense expense, String type,
                            BigDecimal debitAmount, BigDecimal creditAmount,
                            LocalDate entryDate, String description, String referenceNumber) {
        LedgerEntry entry = new LedgerEntry();
        entry.setExpense(expense);
        entry.setEntryDate(entryDate);
        entry.setEntryType(type);
        entry.setDepartmentName(expense.getDepartmentName());
        entry.setCategory(expense.getCategory());
        entry.setDebitAmount(debitAmount);
        entry.setCreditAmount(creditAmount);
        entry.setDescription(description);
        entry.setReferenceNumber(referenceNumber);
        ledgerEntryRepository.save(entry);
    }

    public List<LedgerEntry> getLedgerEntries(Long expenseId, String entryType) {
        if (expenseId != null) {
            return ledgerEntryRepository.findByExpense_IdOrderByIdAsc(expenseId);
        } else if (entryType != null && !entryType.isBlank()) {
            return ledgerEntryRepository.findByEntryTypeOrderByEntryDateDescIdDesc(entryType);
        }
        return ledgerEntryRepository.findAllByOrderByEntryDateDescIdDesc();
    }
}
