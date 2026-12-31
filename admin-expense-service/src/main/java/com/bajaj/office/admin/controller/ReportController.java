package com.bajaj.office.admin.controller;

import com.bajaj.office.admin.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/reports")
@Tag(name = "Admin Reports", description = "Monthly, yearly, and category-wise Admin expenditure reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/monthly")
    @Operation(summary = "Get monthly Admin expenditure report")
    public Map<String, Object> getMonthlyReport(@RequestParam int year, @RequestParam int month) {
        return reportService.getMonthlyReport(year, month);
    }

    @GetMapping("/yearly")
    @Operation(summary = "Get yearly Admin expenditure and budget utilization report")
    public Map<String, Object> getYearlyReport(@RequestParam int year) {
        return reportService.getYearlyReport(year);
    }

    @GetMapping("/category-summary")
    @Operation(summary = "Get category-wise Admin spending summary for a year")
    public List<Map<String, Object>> getCategorySummary(@RequestParam int year) {
        return reportService.getCategorySummary(year);
    }
}
