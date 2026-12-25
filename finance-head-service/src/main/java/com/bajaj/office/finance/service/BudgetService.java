package com.bajaj.office.finance.service;

import com.bajaj.office.finance.entity.DepartmentBudget;
import com.bajaj.office.finance.repository.DepartmentBudgetRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;

@Service
public class BudgetService {

    private static final Set<String> VALID_DEPARTMENTS = Set.of("EMPLOYEE", "HR", "ADMIN");

    private final DepartmentBudgetRepository budgetRepository;

    public BudgetService(DepartmentBudgetRepository budgetRepository) {
        this.budgetRepository = budgetRepository;
    }

    @Transactional
    public DepartmentBudget createBudget(DepartmentBudget request) {
        if (request.getDepartment() == null || request.getDepartment().isBlank()
                || request.getBudgetYear() == null
                || request.getAllocatedAmount() == null
                || request.getAllocatedAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("department, budgetYear, and a positive allocatedAmount are required");
        }
        String dept = request.getDepartment().toUpperCase();
        if (!VALID_DEPARTMENTS.contains(dept)) {
            throw new IllegalArgumentException("Invalid department: " + dept + ". Use EMPLOYEE, HR, or ADMIN");
        }
        if (budgetRepository.findByDepartmentAndBudgetYear(dept, request.getBudgetYear()).isPresent()) {
            throw new IllegalArgumentException("Budget already exists for " + dept + " year " + request.getBudgetYear());
        }

        request.setId(null);
        request.setDepartment(dept);
        request.setSpentAmount(BigDecimal.ZERO);
        return budgetRepository.save(request);
    }

    public List<DepartmentBudget> getAllBudgets(Integer year) {
        if (year != null) {
            return budgetRepository.findByBudgetYearOrderByDepartmentAsc(year);
        }
        return budgetRepository.findAllByOrderByBudgetYearDescDepartmentAsc();
    }

    public DepartmentBudget getBudgetByDepartmentAndYear(String department, Integer year) {
        String dept = department.toUpperCase();
        return budgetRepository.findByDepartmentAndBudgetYear(dept, year)
                .orElseThrow(() -> new RuntimeException("Budget not configured for " + dept + " year " + year));
    }

    @Transactional
    public DepartmentBudget updateBudget(Long id, DepartmentBudget request) {
        DepartmentBudget budget = budgetRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Budget not found with ID: " + id));

        if (request.getAllocatedAmount() == null) {
            throw new IllegalArgumentException("allocatedAmount is required");
        }
        if (request.getAllocatedAmount().compareTo(budget.getSpentAmount()) < 0) {
            throw new IllegalArgumentException("Allocated amount cannot be less than already spent amount: "
                    + budget.getSpentAmount());
        }

        budget.setAllocatedAmount(request.getAllocatedAmount());
        budget.setNotes(request.getNotes());
        return budgetRepository.save(budget);
    }

    @Transactional
    public void recordSpendIfBudgetExists(String department, int year, BigDecimal amount) {
        budgetRepository.findByDepartmentAndBudgetYear(department, year).ifPresent(budget -> {
            budget.setSpentAmount(budget.getSpentAmount().add(amount));
            budgetRepository.save(budget);
        });
    }

    public BigDecimal calculatePercent(BigDecimal part, BigDecimal total) {
        if (total == null || total.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return part.multiply(BigDecimal.valueOf(100))
                .divide(total, 2, RoundingMode.HALF_UP);
    }
}
