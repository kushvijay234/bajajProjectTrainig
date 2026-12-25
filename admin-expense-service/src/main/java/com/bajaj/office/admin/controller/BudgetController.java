package com.bajaj.office.admin.controller;

import com.bajaj.office.admin.entity.DepartmentBudget;
import com.bajaj.office.admin.service.BudgetService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/budgets")
public class BudgetController {

    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DepartmentBudget createBudget(@RequestBody DepartmentBudget request) {
        return budgetService.createBudget(request);
    }

    @GetMapping
    public List<DepartmentBudget> getAllBudgets() {
        return budgetService.getAllBudgets();
    }

    @GetMapping("/{year}")
    public DepartmentBudget getBudgetByYear(@PathVariable Integer year) {
        return budgetService.getBudgetByYear(year);
    }

    @PutMapping("/{id}")
    public DepartmentBudget updateBudget(@PathVariable Long id, @RequestBody DepartmentBudget request) {
        return budgetService.updateBudget(id, request);
    }
}
