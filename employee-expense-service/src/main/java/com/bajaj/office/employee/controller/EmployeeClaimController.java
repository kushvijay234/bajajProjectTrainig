package com.bajaj.office.employee.controller;

import com.bajaj.office.employee.entity.ClaimPayment;
import com.bajaj.office.employee.entity.EmployeeExpenseClaim;
import com.bajaj.office.employee.service.EmployeeClaimService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/employee/claims")
public class EmployeeClaimController {

    private final EmployeeClaimService claimService;

    public EmployeeClaimController(EmployeeClaimService claimService) {
        this.claimService = claimService;
    }

    /** Step 1: Employee submits a new expense claim */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeExpenseClaim submitClaim(@RequestBody EmployeeExpenseClaim request) {
        return claimService.submitClaim(request);
    }

    /** List/filter employee expense claims */
    @GetMapping
    public List<EmployeeExpenseClaim> getAllClaims(
            @RequestParam(required = false) String employeeId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        return claimService.getAllClaims(employeeId, status, category, year, month);
    }

    /** List all Employee expense categories */
    @GetMapping("/categories")
    public List<Map<String, String>> getCategories() {
        return claimService.getCategories();
    }

    /** View a single claim by ID */
    @GetMapping("/{id}")
    public EmployeeExpenseClaim getClaimById(@PathVariable Long id) {
        return claimService.getClaimById(id);
    }

    /** Step 2: Reporting Manager verifies business purpose */
    @PostMapping("/{id}/verify-manager")
    public EmployeeExpenseClaim verifyByManager(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return claimService.verifyByManager(id, request);
    }

    /** Step 3: Finance verifies policy limits */
    @PostMapping("/{id}/verify-finance")
    public EmployeeExpenseClaim verifyByFinance(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return claimService.verifyByFinance(id, request);
    }

    /** Step 4: Authorized manager approves or rejects claim */
    @PostMapping("/{id}/approve")
    public EmployeeExpenseClaim approveClaim(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return claimService.approveClaim(id, request);
    }

    /** Step 5: Finance processes reimbursement payment */
    @PostMapping("/{id}/pay")
    public EmployeeExpenseClaim payClaim(@PathVariable Long id, @RequestBody ClaimPayment request) {
        return claimService.payClaim(id, request);
    }

    /** Delete a SUBMITTED or REJECTED claim */
    @DeleteMapping("/{id}")
    public String deleteClaim(@PathVariable Long id) {
        claimService.deleteClaim(id);
        return "Claim deleted successfully";
    }
}
