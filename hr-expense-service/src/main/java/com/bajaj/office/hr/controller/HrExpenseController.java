package com.bajaj.office.hr.controller;

import com.bajaj.office.hr.entity.HrExpense;
import com.bajaj.office.hr.entity.HrPayment;
import com.bajaj.office.hr.service.HrExpenseService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/hr/expenses")
public class HrExpenseController {

    private final HrExpenseService expenseService;

    public HrExpenseController(HrExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    /** Step 1: Initiate a new HR expense */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HrExpense createExpense(@RequestBody HrExpense request) {
        return expenseService.createExpense(request);
    }

    /** List/filter HR expenses */
    @GetMapping
    public List<HrExpense> getAllExpenses(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        return expenseService.getAllExpenses(status, category, year, month);
    }

    /** List all HR expense categories */
    @GetMapping("/categories")
    public List<Map<String, String>> getCategories() {
        return expenseService.getCategories();
    }

    /** View a single HR expense by ID */
    @GetMapping("/{id}")
    public HrExpense getExpenseById(@PathVariable Long id) {
        return expenseService.getExpenseById(id);
    }

    /** Step 2: HR Head approves or rejects expense */
    @PostMapping("/{id}/approve")
    public HrExpense approveExpense(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return expenseService.approveExpense(id, request);
    }

    /** Step 3: Finance verifies approved HR expense */
    @PostMapping("/{id}/verify-finance")
    public HrExpense verifyByFinance(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return expenseService.verifyByFinance(id, request);
    }

    /** Step 4: Record payment for verified HR expense */
    @PostMapping("/{id}/pay")
    public HrExpense payExpense(@PathVariable Long id, @RequestBody HrPayment request) {
        return expenseService.payExpense(id, request);
    }

    /** Delete an INITIATED or REJECTED HR expense */
    @DeleteMapping("/{id}")
    public String deleteExpense(@PathVariable Long id) {
        expenseService.deleteExpense(id);
        return "HR expense deleted successfully";
    }
}
