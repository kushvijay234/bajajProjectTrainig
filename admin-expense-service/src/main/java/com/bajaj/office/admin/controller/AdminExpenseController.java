package com.bajaj.office.admin.controller;

import com.bajaj.office.admin.entity.AdminExpense;
import com.bajaj.office.admin.entity.PaymentRecord;
import com.bajaj.office.admin.service.AdminExpenseService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/expenses")
public class AdminExpenseController {

    private final AdminExpenseService expenseService;

    public AdminExpenseController(AdminExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    /** Step 1 & 2: Initiate and classify a new Admin expense */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminExpense createExpense(@RequestBody AdminExpense request) {
        return expenseService.createExpense(request);
    }

    /** List all expenses with optional filters */
    @GetMapping
    public List<AdminExpense> getAllExpenses(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        return expenseService.getAllExpenses(status, category, year, month);
    }

    /** Get all Admin expense categories and examples */
    @GetMapping("/categories")
    public List<Map<String, String>> getCategories() {
        return expenseService.getAdminCategories();
    }

    /** Get full details of a single expense */
    @GetMapping("/{id}")
    public AdminExpense getExpenseById(@PathVariable Long id) {
        return expenseService.getExpenseById(id);
    }

    /** Step 3: Verify available departmental budget */
    @PostMapping("/{id}/verify-budget")
    public AdminExpense verifyBudget(@PathVariable Long id) {
        return expenseService.verifyBudget(id);
    }

    /** Step 4: Department Head / Finance Manager approval or rejection */
    @PostMapping("/{id}/approve")
    public AdminExpense approveExpense(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return expenseService.approveExpense(id, request);
    }

    /** Step 5: Mark approved expense as executed */
    @PostMapping("/{id}/execute")
    public AdminExpense executeExpense(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return expenseService.executeExpense(id, request);
    }

    /** Step 6: Finance verification of amount and approval */
    @PostMapping("/{id}/verify-finance")
    public AdminExpense verifyFinance(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return expenseService.verifyFinance(id, request);
    }

    /** Step 7 & 8: Process payment and update ledger & budget */
    @PostMapping("/{id}/pay")
    public AdminExpense processPayment(@PathVariable Long id, @RequestBody PaymentRecord request) {
        return expenseService.processPayment(id, request);
    }

    /** Delete an expense (only INITIATED, BUDGET_EXCEEDED, or REJECTED) */
    @DeleteMapping("/{id}")
    public String deleteExpense(@PathVariable Long id) {
        expenseService.deleteExpense(id);
        return "Expense deleted successfully";
    }
}
