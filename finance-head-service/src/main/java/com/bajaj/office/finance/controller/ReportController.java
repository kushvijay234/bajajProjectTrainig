package com.bajaj.office.finance.controller;

import com.bajaj.office.finance.service.ReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/finance/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    /** Consolidated monthly report across EMPLOYEE, HR, and ADMIN */
    @GetMapping("/monthly")
    public Map<String, Object> getMonthlyReport(@RequestParam int year, @RequestParam int month) {
        return reportService.getMonthlyReport(year, month);
    }

    /** Consolidated yearly report with budget utilization and monthly trend */
    @GetMapping("/yearly")
    public Map<String, Object> getYearlyReport(@RequestParam int year) {
        return reportService.getYearlyReport(year);
    }

    /** Detailed report for a single department (EMPLOYEE, HR, or ADMIN) */
    @GetMapping("/department")
    public Map<String, Object> getDepartmentReport(@RequestParam String department, @RequestParam int year) {
        return reportService.getDepartmentReport(department, year);
    }

    /** Category-wise spending summary across all modules or filtered by department */
    @GetMapping("/category-summary")
    public List<Map<String, Object>> getCategorySummary(
            @RequestParam int year,
            @RequestParam(required = false) String department) {
        return reportService.getCategorySummary(year, department);
    }

    /** Executive dashboard summary for Finance Head */
    @GetMapping("/dashboard")
    public Map<String, Object> getDashboard(@RequestParam int year) {
        return reportService.getDashboard(year);
    }
}
