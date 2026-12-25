package com.bajaj.office.admin.repository;

import com.bajaj.office.admin.entity.LedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {

    List<LedgerEntry> findByExpense_IdOrderByIdAsc(Long expenseId);

    List<LedgerEntry> findByEntryTypeOrderByEntryDateDescIdDesc(String entryType);

    List<LedgerEntry> findAllByOrderByEntryDateDescIdDesc();
}
