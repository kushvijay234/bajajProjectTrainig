package com.bajaj.office.admin.controller;

import com.bajaj.office.admin.entity.AdminExpense;
import com.bajaj.office.admin.entity.PaymentRecord;
import com.bajaj.office.admin.service.AdminExpenseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/expenses")
@Tag(name = "Admin Expenses", description = "Full Admin operational expenditure lifecycle: initiate, budget check, approve, execute, verify, and pay")
public class AdminExpenseController {

    private final AdminExpenseService expenseService;

    public AdminExpenseController(AdminExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Step 1 & 2: Initiate and classify a new Admin expense")
    public AdminExpense createExpense(@RequestBody AdminExpense request) {
        return expenseService.createExpense(request);
    }

    @GetMapping
    @Operation(summary = "List or filter Admin expenses")
    public List<AdminExpense> getAllExpenses(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        return expenseService.getAllExpenses(status, category, year, month);
    }

    @GetMapping("/categories")
    @Operation(summary = "List all Admin expense categories and examples")
    public List<Map<String, String>> getCategories() {
        return expenseService.getAdminCategories();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get Admin expense details by ID")
    public AdminExpense getExpenseById(@PathVariable Long id) {
        return expenseService.getExpenseById(id);
    }

    @PostMapping("/{id}/verify-budget")
    @Operation(summary = "Step 3: Verify available departmental budget and reserve amount")
    public AdminExpense verifyBudget(@PathVariable Long id) {
        return expenseService.verifyBudget(id);
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Step 4: Department Head or Finance Manager approves/rejects expense")
    public AdminExpense approveExpense(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return expenseService.approveExpense(id, request);
    }

    @PostMapping("/{id}/execute")
    @Operation(summary = "Step 5: Mark approved expense as executed")
    public AdminExpense executeExpense(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return expenseService.executeExpense(id, request);
    }

    @PostMapping("/{id}/verify-finance")
    @Operation(summary = "Step 6: Finance verification (books EXPENDITURE & PAYABLE in ledger)")
    public AdminExpense verifyFinance(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return expenseService.verifyFinance(id, request);
    }

    @PostMapping("/{id}/pay")
    @Operation(summary = "Step 7 & 8: Process payment and update ledger & budget")
    public AdminExpense processPayment(@PathVariable Long id, @RequestBody PaymentRecord request) {
        return expenseService.processPayment(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an INITIATED, BUDGET_EXCEEDED, or REJECTED expense")
    public String deleteExpense(@PathVariable Long id) {
        expenseService.deleteExpense(id);
        return "Expense deleted successfully";
    }
}
