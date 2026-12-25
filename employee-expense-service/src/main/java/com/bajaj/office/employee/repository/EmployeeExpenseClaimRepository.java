package com.bajaj.office.employee.repository;

import com.bajaj.office.employee.entity.EmployeeExpenseClaim;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface EmployeeExpenseClaimRepository extends JpaRepository<EmployeeExpenseClaim, Long> {

    List<EmployeeExpenseClaim> findByEmployeeId(String employeeId);

    List<EmployeeExpenseClaim> findByEmployeeIdAndExpenseDateBetween(
            String employeeId, LocalDate startDate, LocalDate endDate);

    List<EmployeeExpenseClaim> findByStatus(String status);

    List<EmployeeExpenseClaim> findByCategory(String category);

    List<EmployeeExpenseClaim> findByExpenseDateBetween(LocalDate startDate, LocalDate endDate);
}
