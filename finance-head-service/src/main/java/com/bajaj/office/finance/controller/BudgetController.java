package com.bajaj.office.finance.controller;

import com.bajaj.office.finance.entity.DepartmentBudget;
import com.bajaj.office.finance.service.BudgetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/finance/budgets")
@Tag(name = "Department Budgets", description = "Allocate, view, and update yearly budgets for EMPLOYEE, HR, and ADMIN")
public class BudgetController {

    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Allocate yearly budget for EMPLOYEE, HR, or ADMIN")
    public DepartmentBudget createBudget(@RequestBody DepartmentBudget request) {
        return budgetService.createBudget(request);
    }

    @GetMapping
    @Operation(summary = "List budgets across all departments (optional year filter)")
    public List<DepartmentBudget> getAllBudgets(@RequestParam(required = false) Integer year) {
        return budgetService.getAllBudgets(year);
    }

    @GetMapping("/{department}/{year}")
    @Operation(summary = "Get budget for a specific department and year")
    public DepartmentBudget getBudget(@PathVariable String department, @PathVariable Integer year) {
        return budgetService.getBudgetByDepartmentAndYear(department, year);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update allocated budget amount")
    public DepartmentBudget updateBudget(@PathVariable Long id, @RequestBody DepartmentBudget request) {
        return budgetService.updateBudget(id, request);
    }
}
