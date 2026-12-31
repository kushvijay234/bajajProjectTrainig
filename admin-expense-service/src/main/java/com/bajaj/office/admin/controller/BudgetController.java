package com.bajaj.office.admin.controller;

import com.bajaj.office.admin.entity.DepartmentBudget;
import com.bajaj.office.admin.service.BudgetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/budgets")
@Tag(name = "Admin Budgets", description = "Allocate, view, and update yearly Admin departmental budgets")
public class BudgetController {

    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create yearly Admin budget")
    public DepartmentBudget createBudget(@RequestBody DepartmentBudget request) {
        return budgetService.createBudget(request);
    }

    @GetMapping
    @Operation(summary = "List all Admin budgets")
    public List<DepartmentBudget> getAllBudgets() {
        return budgetService.getAllBudgets();
    }

    @GetMapping("/{year}")
    @Operation(summary = "Get Admin budget summary for a specific year")
    public DepartmentBudget getBudgetByYear(@PathVariable Integer year) {
        return budgetService.getBudgetByYear(year);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update allocated budget amount")
    public DepartmentBudget updateBudget(@PathVariable Long id, @RequestBody DepartmentBudget request) {
        return budgetService.updateBudget(id, request);
    }
}
