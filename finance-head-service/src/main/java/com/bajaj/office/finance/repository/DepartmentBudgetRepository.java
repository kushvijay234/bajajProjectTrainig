package com.bajaj.office.finance.repository;

import com.bajaj.office.finance.entity.DepartmentBudget;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DepartmentBudgetRepository extends JpaRepository<DepartmentBudget, Long> {

    Optional<DepartmentBudget> findByDepartmentAndBudgetYear(String department, Integer budgetYear);

    List<DepartmentBudget> findByBudgetYearOrderByDepartmentAsc(Integer budgetYear);

    List<DepartmentBudget> findAllByOrderByBudgetYearDescDepartmentAsc();
}
