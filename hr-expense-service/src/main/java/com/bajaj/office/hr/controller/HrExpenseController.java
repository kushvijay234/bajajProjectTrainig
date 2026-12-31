package com.bajaj.office.hr.controller;

import com.bajaj.office.hr.entity.HrExpense;
import com.bajaj.office.hr.entity.HrPayment;
import com.bajaj.office.hr.service.HrExpenseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/hr/expenses")
@Tag(name = "HR Expenses", description = "Manage HR recruitment, training, welfare, engagement, onboarding, payroll, and recognition expenses")
public class HrExpenseController {

    private final HrExpenseService expenseService;

    public HrExpenseController(HrExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Step 1: Initiate a new HR expense")
    public HrExpense createExpense(@RequestBody HrExpense request) {
        return expenseService.createExpense(request);
    }

    @GetMapping
    @Operation(summary = "List or filter HR expenses")
    public List<HrExpense> getAllExpenses(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        return expenseService.getAllExpenses(status, category, year, month);
    }

    @GetMapping("/categories")
    @Operation(summary = "List all supported HR expense categories")
    public List<Map<String, String>> getCategories() {
        return expenseService.getCategories();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get HR expense details by ID")
    public HrExpense getExpenseById(@PathVariable Long id) {
        return expenseService.getExpenseById(id);
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Step 2: HR Head approves or rejects expense")
    public HrExpense approveExpense(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return expenseService.approveExpense(id, request);
    }

    @PostMapping("/{id}/verify-finance")
    @Operation(summary = "Step 3: Finance verifies approved HR expense")
    public HrExpense verifyByFinance(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return expenseService.verifyByFinance(id, request);
    }

    @PostMapping("/{id}/pay")
    @Operation(summary = "Step 4: Process payment for verified HR expense (BANK, CASH, UPI, CHEQUE)")
    public HrExpense payExpense(@PathVariable Long id, @RequestBody HrPayment request) {
        return expenseService.payExpense(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an INITIATED or REJECTED HR expense")
    public String deleteExpense(@PathVariable Long id) {
        expenseService.deleteExpense(id);
        return "HR expense deleted successfully";
    }
}
