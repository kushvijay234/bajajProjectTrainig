package com.bajaj.office.finance.controller;

import com.bajaj.office.finance.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/finance/reports")
@Tag(name = "Consolidated Reports", description = "Combined monthly, yearly, department-wise, category-wise, and dashboard reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/monthly")
    @Operation(summary = "Consolidated monthly report across EMPLOYEE, HR, and ADMIN")
    public Map<String, Object> getMonthlyReport(@RequestParam int year, @RequestParam int month) {
        return reportService.getMonthlyReport(year, month);
    }

    @GetMapping("/yearly")
    @Operation(summary = "Consolidated yearly report with budget utilization and monthly trend")
    public Map<String, Object> getYearlyReport(@RequestParam int year) {
        return reportService.getYearlyReport(year);
    }

    @GetMapping("/department")
    @Operation(summary = "Detailed yearly report for a single department")
    public Map<String, Object> getDepartmentReport(@RequestParam String department, @RequestParam int year) {
        return reportService.getDepartmentReport(department, year);
    }

    @GetMapping("/category-summary")
    @Operation(summary = "Category-wise spending summary across all modules or one department")
    public List<Map<String, Object>> getCategorySummary(
            @RequestParam int year,
            @RequestParam(required = false) String department) {
        return reportService.getCategorySummary(year, department);
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Executive dashboard summary for Finance Head")
    public Map<String, Object> getDashboard(@RequestParam int year) {
        return reportService.getDashboard(year);
    }
}
