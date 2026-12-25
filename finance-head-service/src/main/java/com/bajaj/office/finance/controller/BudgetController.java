package com.bajaj.office.finance.controller;

import com.bajaj.office.finance.entity.DepartmentBudget;
import com.bajaj.office.finance.service.BudgetService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/finance/budgets")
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
    public List<DepartmentBudget> getAllBudgets(@RequestParam(required = false) Integer year) {
        return budgetService.getAllBudgets(year);
    }

    @GetMapping("/{department}/{year}")
    public DepartmentBudget getBudget(@PathVariable String department, @PathVariable Integer year) {
        return budgetService.getBudgetByDepartmentAndYear(department, year);
    }

    @PutMapping("/{id}")
    public DepartmentBudget updateBudget(@PathVariable Long id, @RequestBody DepartmentBudget request) {
        return budgetService.updateBudget(id, request);
    }
}
