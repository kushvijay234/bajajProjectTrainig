package com.bajaj.office.hr.service;

import com.bajaj.office.hr.entity.HrExpense;
import com.bajaj.office.hr.repository.HrExpenseRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@Service
public class ReportService {

    private static final List<String> CATEGORIES = List.of(
            "RECRUITMENT",
            "TRAINING_DEVELOPMENT",
            "EMPLOYEE_WELFARE",
            "EMPLOYEE_ENGAGEMENT",
            "EMPLOYEE_ONBOARDING",
            "PAYROLL_ADMINISTRATION",
            "RECOGNITION_REWARDS"
    );

    private final HrExpenseRepository expenseRepository;

    public ReportService(HrExpenseRepository expenseRepository) {
        this.expenseRepository = expenseRepository;
    }

    public Map<String, Object> getMonthlyReport(int year, int month) {
        YearMonth ym = YearMonth.of(year, month);
        List<HrExpense> expenses = expenseRepository.findByExpenseDateBetween(
                ym.atDay(1), ym.atEndOfMonth());
        return buildSummaryReport(expenses, year, month);
    }

    public Map<String, Object> getYearlyReport(int year) {
        List<HrExpense> expenses = expenseRepository.findByExpenseDateBetween(
                LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));

        Map<Integer, BigDecimal> monthlyPaidTotals = new LinkedHashMap<>();
        for (int m = 1; m <= 12; m++) {
            monthlyPaidTotals.put(m, BigDecimal.ZERO);
        }

        for (HrExpense expense : expenses) {
            if ("PAID".equals(expense.getStatus())) {
                int month = expense.getExpenseDate().getMonthValue();
                monthlyPaidTotals.put(month, monthlyPaidTotals.get(month).add(expense.getAmount()));
            }
        }

        Map<String, Object> report = buildSummaryReport(expenses, year, null);
        report.put("monthlyPaidTotals", monthlyPaidTotals);
        return report;
    }

    public List<Map<String, Object>> getCategorySummary(int year) {
        List<HrExpense> expenses = expenseRepository.findByExpenseDateBetween(
                LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
        return buildCategorySummary(expenses);
    }

    private Map<String, Object> buildSummaryReport(List<HrExpense> expenses, int year, Integer month) {
        BigDecimal totalRequested = BigDecimal.ZERO;
        BigDecimal totalPaid = BigDecimal.ZERO;
        BigDecimal totalPending = BigDecimal.ZERO;

        for (HrExpense expense : expenses) {
            if ("REJECTED".equals(expense.getStatus())) {
                continue;
            }
            totalRequested = totalRequested.add(expense.getAmount());
            if ("PAID".equals(expense.getStatus())) {
                totalPaid = totalPaid.add(expense.getAmount());
            } else {
                totalPending = totalPending.add(expense.getAmount());
            }
        }

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("departmentName", "HR");
        report.put("year", year);
        if (month != null) {
            report.put("month", month);
        }
        report.put("totalExpensesCount", expenses.size());
        report.put("totalRequestedAmount", totalRequested);
        report.put("totalPaidAmount", totalPaid);
        report.put("totalPendingAmount", totalPending);
        report.put("categoryBreakdown", buildCategorySummary(expenses));
        return report;
    }

    private List<Map<String, Object>> buildCategorySummary(List<HrExpense> expenses) {
        Map<String, Map<String, Object>> summaryMap = new LinkedHashMap<>();
        for (String cat : CATEGORIES) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("category", cat);
            row.put("expenseCount", 0L);
            row.put("totalRequestedAmount", BigDecimal.ZERO);
            row.put("totalPaidAmount", BigDecimal.ZERO);
            summaryMap.put(cat, row);
        }

        for (HrExpense expense : expenses) {
            if ("REJECTED".equals(expense.getStatus())) {
                continue;
            }
            Map<String, Object> row = summaryMap.get(expense.getCategory());
            if (row == null) {
                continue;
            }
            row.put("expenseCount", (Long) row.get("expenseCount") + 1L);
            row.put("totalRequestedAmount", ((BigDecimal) row.get("totalRequestedAmount")).add(expense.getAmount()));
            if ("PAID".equals(expense.getStatus())) {
                row.put("totalPaidAmount", ((BigDecimal) row.get("totalPaidAmount")).add(expense.getAmount()));
            }
        }

        return new ArrayList<>(summaryMap.values());
    }
}
