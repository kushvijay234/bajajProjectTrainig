package com.bajaj.office.admin.controller;

import com.bajaj.office.admin.service.ReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/monthly")
    public Map<String, Object> getMonthlyReport(@RequestParam int year, @RequestParam int month) {
        return reportService.getMonthlyReport(year, month);
    }

    @GetMapping("/yearly")
    public Map<String, Object> getYearlyReport(@RequestParam int year) {
        return reportService.getYearlyReport(year);
    }

    @GetMapping("/category-summary")
    public List<Map<String, Object>> getCategorySummary(@RequestParam int year) {
        return reportService.getCategorySummary(year);
    }
}
