package com.bajaj.office.employee.controller;

import com.bajaj.office.employee.entity.ClaimPayment;
import com.bajaj.office.employee.entity.EmployeeExpenseClaim;
import com.bajaj.office.employee.service.EmployeeClaimService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/employee/claims")
@Tag(name = "Employee Claims", description = "Submit, HR/Admin approve, Finance Head approve, reject, and pay employee reimbursement claims")
public class EmployeeClaimController {

    private final EmployeeClaimService claimService;

    public EmployeeClaimController(EmployeeClaimService claimService) {
        this.claimService = claimService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Step 1: Logged-in employee submits a new expense claim")
    public EmployeeExpenseClaim submitClaim(@RequestBody EmployeeExpenseClaim request,
                                            Authentication authentication) {
        String employeeCode = getDetail(authentication, "employeeCode");
        String fullName = getDetail(authentication, "fullName");
        if (isRole(authentication, "EMPLOYEE")) {
            if (employeeCode == null || employeeCode.isBlank() || fullName == null || fullName.isBlank()) {
                throw new AccessDeniedException("Employee identity missing from token");
            }
            request.setEmployeeId(employeeCode);
            request.setEmployeeName(fullName);
        }
        return claimService.submitClaim(request);
    }

    @GetMapping
    @Operation(summary = "List or filter employee expense claims (EMPLOYEE sees only own claims)")
    public List<EmployeeExpenseClaim> getAllClaims(
            @RequestParam(required = false) String employeeId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            Authentication authentication) {
        String effectiveEmployeeId = isRole(authentication, "EMPLOYEE")
                ? getDetail(authentication, "employeeCode")
                : employeeId;
        return claimService.getAllClaims(effectiveEmployeeId, status, category, year, month);
    }

    @GetMapping("/categories")
    @Operation(summary = "List all supported employee expense categories")
    public List<Map<String, String>> getCategories() {
        return claimService.getCategories();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get claim details by ID")
    public EmployeeExpenseClaim getClaimById(@PathVariable Long id, Authentication authentication) {
        EmployeeExpenseClaim claim = claimService.getClaimById(id);
        enforceEmployeeOwnership(claim, authentication);
        return claim;
    }

    @PostMapping("/{id}/approve-hr")
    @Operation(summary = "Step 2a: HR approves or rejects employee claim")
    public EmployeeExpenseClaim approveByHr(@PathVariable Long id,
                                            @RequestBody Map<String, Object> request,
                                            Authentication authentication) {
        return claimService.approveByHr(id, withDefaultActor(request, "approvedBy", authentication));
    }

    @PostMapping("/{id}/approve-admin")
    @Operation(summary = "Step 2b: Admin approves or rejects employee claim")
    public EmployeeExpenseClaim approveByAdmin(@PathVariable Long id,
                                               @RequestBody Map<String, Object> request,
                                               Authentication authentication) {
        return claimService.approveByAdmin(id, withDefaultActor(request, "approvedBy", authentication));
    }

    @PostMapping("/{id}/verify-manager")
    @Operation(summary = "Legacy: Reporting Manager verifies business purpose")
    public EmployeeExpenseClaim verifyByManager(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return claimService.verifyByManager(id, request);
    }

    @PostMapping("/{id}/verify-finance")
    @Operation(summary = "Legacy: Finance verifies policy limits and claim amount")
    public EmployeeExpenseClaim verifyByFinance(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return claimService.verifyByFinance(id, request);
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Step 3: Finance Head approves or rejects claim after HR & Admin approval")
    public EmployeeExpenseClaim approveClaim(@PathVariable Long id,
                                             @RequestBody Map<String, Object> request,
                                             Authentication authentication) {
        return claimService.approveClaim(id, withDefaultActor(request, "approvedBy", authentication));
    }

    @PostMapping("/{id}/pay")
    @Operation(summary = "Step 4: Finance Head releases funds / records payment (BANK, CASH, UPI, CHEQUE)")
    public EmployeeExpenseClaim payClaim(@PathVariable Long id,
                                         @RequestBody ClaimPayment request,
                                         Authentication authentication) {
        if (request.getPaidBy() == null || request.getPaidBy().isBlank()) {
            String fullName = getDetail(authentication, "fullName");
            if (fullName != null && !fullName.isBlank()) {
                request.setPaidBy(fullName);
            }
        }
        return claimService.payClaim(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a SUBMITTED or REJECTED claim")
    public String deleteClaim(@PathVariable Long id, Authentication authentication) {
        EmployeeExpenseClaim claim = claimService.getClaimById(id);
        enforceEmployeeOwnership(claim, authentication);
        claimService.deleteClaim(id);
        return "Claim deleted successfully";
    }

    private void enforceEmployeeOwnership(EmployeeExpenseClaim claim, Authentication authentication) {
        if (isRole(authentication, "EMPLOYEE")) {
            String employeeCode = getDetail(authentication, "employeeCode");
            if (employeeCode == null || !employeeCode.equalsIgnoreCase(claim.getEmployeeId())) {
                throw new AccessDeniedException("You can only access your own claims.");
            }
        }
    }

    private Map<String, Object> withDefaultActor(Map<String, Object> body, String key, Authentication auth) {
        Map<String, Object> copy = body != null ? new HashMap<>(body) : new HashMap<>();
        Object val = copy.get(key);
        if (val == null || String.valueOf(val).isBlank()) {
            String fullName = getDetail(auth, "fullName");
            if (fullName != null && !fullName.isBlank()) {
                copy.put(key, fullName);
            }
        }
        return copy;
    }

    private boolean isRole(Authentication auth, String role) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> ("ROLE_" + role).equals(a.getAuthority()));
    }

    @SuppressWarnings("unchecked")
    private String getDetail(Authentication auth, String key) {
        if (auth != null && auth.getDetails() instanceof Map<?, ?> map) {
            Object val = ((Map<String, Object>) map).get(key);
            return val != null ? String.valueOf(val) : null;
        }
        return null;
    }
}
