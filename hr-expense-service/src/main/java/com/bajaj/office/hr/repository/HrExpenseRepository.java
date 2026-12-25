package com.bajaj.office.hr.repository;

import com.bajaj.office.hr.entity.HrExpense;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface HrExpenseRepository extends JpaRepository<HrExpense, Long> {

    List<HrExpense> findByStatus(String status);

    List<HrExpense> findByCategory(String category);

    List<HrExpense> findByExpenseDateBetween(LocalDate startDate, LocalDate endDate);
}
