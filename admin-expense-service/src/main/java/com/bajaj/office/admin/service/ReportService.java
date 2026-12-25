package com.bajaj.office.admin.service;

import com.bajaj.office.admin.entity.AdminExpense;
import com.bajaj.office.admin.entity.DepartmentBudget;
import com.bajaj.office.admin.repository.AdminExpenseRepository;
import com.bajaj.office.admin.repository.DepartmentBudgetRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@Service
public class ReportService {

    private static final List<String> CATEGORIES = List.of(
            "OFFICE_RENT", "UTILITIES", "STATIONERY", "MAINTENANCE",
            "IT_EXPENSES", "HOUSEKEEPING", "SECURITY", "ADMINISTRATIVE", "MISCELLANEOUS"
    );

    private final AdminExpenseRepository expenseRepository;
    private final DepartmentBudgetRepository budgetRepository;

    @Value("${app.department.name:ADMIN}")
    private String departmentName;

    public ReportService(AdminExpenseRepository expenseRepository,
                         DepartmentBudgetRepository budgetRepository) {
        this.expenseRepository = expenseRepository;
        this.budgetRepository = budgetRepository;
    }

    public Map<String, Object> getMonthlyReport(int year, int month) {
        YearMonth ym = YearMonth.of(year, month);
        List<AdminExpense> expenses = expenseRepository.findByExpenseDateBetween(ym.atDay(1), ym.atEndOfMonth());

        BigDecimal totalRequested = BigDecimal.ZERO;
        BigDecimal totalPaid = BigDecimal.ZERO;
        BigDecimal totalPending = BigDecimal.ZERO;

        for (AdminExpense expense : expenses) {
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
        report.put("departmentName", departmentName);
        report.put("year", year);
        report.put("month", month);
        report.put("totalExpensesCount", expenses.size());
        report.put("totalRequestedAmount", totalRequested);
        report.put("totalPaidAmount", totalPaid);
        report.put("totalPendingAmount", totalPending);
        report.put("categoryBreakdown", buildCategorySummary(expenses));
        return report;
    }

    public Map<String, Object> getYearlyReport(int year) {
        List<AdminExpense> expenses = expenseRepository.findByExpenseDateBetween(
                LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));

        Map<Integer, BigDecimal> monthlyPaidTotals = new LinkedHashMap<>();
        for (int m = 1; m <= 12; m++) {
            monthlyPaidTotals.put(m, BigDecimal.ZERO);
        }

        BigDecimal totalPaid = BigDecimal.ZERO;
        for (AdminExpense expense : expenses) {
            if ("PAID".equals(expense.getStatus())) {
                int month = expense.getExpenseDate().getMonthValue();
                monthlyPaidTotals.put(month, monthlyPaidTotals.get(month).add(expense.getAmount()));
                totalPaid = totalPaid.add(expense.getAmount());
            }
        }

        Optional<DepartmentBudget> budgetOpt = budgetRepository.findByDepartmentNameAndBudgetYear(departmentName, year);

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("departmentName", departmentName);
        report.put("year", year);
        if (budgetOpt.isPresent()) {
            DepartmentBudget budget = budgetOpt.get();
            report.put("allocatedBudget", budget.getAllocatedAmount());
            report.put("reservedAmount", budget.getReservedAmount());
            report.put("spentAmount", budget.getSpentAmount());
            report.put("availableBudget", budget.getAvailableAmount());
            report.put("budgetUtilizationPercent", budget.getUtilizationPercent());
        } else {
            report.put("allocatedBudget", BigDecimal.ZERO);
            report.put("reservedAmount", BigDecimal.ZERO);
            report.put("spentAmount", totalPaid);
            report.put("availableBudget", BigDecimal.ZERO);
            report.put("budgetUtilizationPercent", BigDecimal.ZERO);
        }
        report.put("totalExpensesCount", expenses.size());
        report.put("totalPaidAmount", totalPaid);
        report.put("monthlyPaidTotals", monthlyPaidTotals);
        report.put("categoryBreakdown", buildCategorySummary(expenses));
        return report;
    }

    public List<Map<String, Object>> getCategorySummary(int year) {
        List<AdminExpense> expenses = expenseRepository.findByExpenseDateBetween(
                LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
        return buildCategorySummary(expenses);
    }

    private List<Map<String, Object>> buildCategorySummary(List<AdminExpense> expenses) {
        Map<String, Map<String, Object>> summaryMap = new LinkedHashMap<>();
        for (String cat : CATEGORIES) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("category", cat);
            row.put("expenseCount", 0L);
            row.put("totalRequestedAmount", BigDecimal.ZERO);
            row.put("totalPaidAmount", BigDecimal.ZERO);
            summaryMap.put(cat, row);
        }

        for (AdminExpense expense : expenses) {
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
