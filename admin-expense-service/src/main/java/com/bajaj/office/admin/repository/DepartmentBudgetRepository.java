package com.bajaj.office.admin.repository;

import com.bajaj.office.admin.entity.DepartmentBudget;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DepartmentBudgetRepository extends JpaRepository<DepartmentBudget, Long> {

    Optional<DepartmentBudget> findByDepartmentNameAndBudgetYear(String departmentName, Integer budgetYear);

    List<DepartmentBudget> findByDepartmentNameOrderByBudgetYearDesc(String departmentName);
}
