package com.bajaj.office.admin.repository;

import com.bajaj.office.admin.entity.AdminExpense;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface AdminExpenseRepository extends JpaRepository<AdminExpense, Long> {

    List<AdminExpense> findByStatus(String status);

    List<AdminExpense> findByCategory(String category);

    List<AdminExpense> findByExpenseDateBetween(LocalDate startDate, LocalDate endDate);

    List<AdminExpense> findByStatusAndCategory(String status, String category);
}
