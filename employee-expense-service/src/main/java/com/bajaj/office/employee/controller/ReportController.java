package com.bajaj.office.employee.controller;

import com.bajaj.office.employee.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/employee/reports")
@Tag(name = "Employee Reports", description = "Monthly, yearly, category-wise, and employee-wise reimbursement reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/monthly")
    @Operation(summary = "Get monthly employee expenditure report (EMPLOYEE sees only own report)")
    public Map<String, Object> getMonthlyReport(@RequestParam int year,
                                                @RequestParam int month,
                                                Authentication authentication) {
        return reportService.getMonthlyReport(year, month, scopedEmployeeId(authentication));
    }

    @GetMapping("/yearly")
    @Operation(summary = "Get yearly employee expenditure report with monthly paid totals (EMPLOYEE sees only own report)")
    public Map<String, Object> getYearlyReport(@RequestParam int year, Authentication authentication) {
        return reportService.getYearlyReport(year, scopedEmployeeId(authentication));
    }

    @GetMapping("/category-summary")
    @Operation(summary = "Get category-wise employee spending summary for a year (EMPLOYEE sees only own report)")
    public List<Map<String, Object>> getCategorySummary(@RequestParam int year, Authentication authentication) {
        return reportService.getCategorySummary(year, scopedEmployeeId(authentication));
    }

    @GetMapping("/employee/{employeeId}")
    @Operation(summary = "Get yearly claim summary for a specific employee")
    public Map<String, Object> getEmployeeReport(@PathVariable String employeeId,
                                                 @RequestParam int year,
                                                 Authentication authentication) {
        String scoped = scopedEmployeeId(authentication);
        if (scoped != null && !scoped.equalsIgnoreCase(employeeId)) {
            throw new AccessDeniedException("You can only view your own expenditure report.");
        }
        return reportService.getEmployeeReport(scoped != null ? scoped : employeeId, year);
    }

    @SuppressWarnings("unchecked")
    private String scopedEmployeeId(Authentication auth) {
        if (auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_EMPLOYEE".equals(a.getAuthority()))) {
            if (auth.getDetails() instanceof Map<?, ?> map) {
                Object val = ((Map<String, Object>) map).get("employeeCode");
                if (val != null && !String.valueOf(val).isBlank()) {
                    return String.valueOf(val);
                }
            }
            throw new AccessDeniedException("Employee identity missing from token");
        }
        return null;
    }
}
