package com.bajaj.office.admin.service;

import com.bajaj.office.admin.entity.DepartmentBudget;
import com.bajaj.office.admin.repository.DepartmentBudgetRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;

@Service
public class BudgetService {

    private final DepartmentBudgetRepository budgetRepository;

    @Value("${app.department.name:ADMIN}")
    private String departmentName;

    public BudgetService(DepartmentBudgetRepository budgetRepository) {
        this.budgetRepository = budgetRepository;
    }

    @Transactional
    public DepartmentBudget createBudget(DepartmentBudget request) {
        if (request.getBudgetYear() == null || request.getAllocatedAmount() == null
                || request.getAllocatedAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Budget year and a positive allocatedAmount are required");
        }
        if (budgetRepository.findByDepartmentNameAndBudgetYear(departmentName, request.getBudgetYear()).isPresent()) {
            throw new IllegalArgumentException("Budget already exists for " + departmentName + " year " + request.getBudgetYear());
        }

        request.setId(null);
        request.setDepartmentName(departmentName);
        request.setReservedAmount(BigDecimal.ZERO);
        request.setSpentAmount(BigDecimal.ZERO);
        return budgetRepository.save(request);
    }

    public List<DepartmentBudget> getAllBudgets() {
        return budgetRepository.findByDepartmentNameOrderByBudgetYearDesc(departmentName);
    }

    public DepartmentBudget getBudgetByYear(Integer year) {
        return budgetRepository.findByDepartmentNameAndBudgetYear(departmentName, year)
                .orElseThrow(() -> new RuntimeException(
                        "Budget not configured for department " + departmentName + " and year " + year));
    }

    @Transactional
    public DepartmentBudget updateBudget(Long id, DepartmentBudget request) {
        DepartmentBudget budget = budgetRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Budget not found with ID: " + id));

        if (request.getAllocatedAmount() == null) {
            throw new IllegalArgumentException("allocatedAmount is required");
        }
        BigDecimal committed = budget.getReservedAmount().add(budget.getSpentAmount());
        if (request.getAllocatedAmount().compareTo(committed) < 0) {
            throw new IllegalArgumentException("Allocated amount cannot be less than committed amount (reserved + spent): " + committed);
        }

        budget.setAllocatedAmount(request.getAllocatedAmount());
        budget.setNotes(request.getNotes());
        return budgetRepository.save(budget);
    }
}
