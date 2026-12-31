package com.bajaj.office.employee.service;

import com.bajaj.office.employee.entity.EmployeeExpenseClaim;
import com.bajaj.office.employee.repository.EmployeeExpenseClaimRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@Service
public class ReportService {

    private static final List<String> CATEGORIES = List.of(
            "OFFICIAL_TRAVEL",
            "LOCAL_CONVEYANCE",
            "FOOD_ACCOMMODATION",
            "BUSINESS_MEETING",
            "EMPLOYEE_REIMBURSEMENT",
            "MOBILE_INTERNET"
    );

    private final EmployeeExpenseClaimRepository claimRepository;

    public ReportService(EmployeeExpenseClaimRepository claimRepository) {
        this.claimRepository = claimRepository;
    }

    public Map<String, Object> getMonthlyReport(int year, int month) {
        return getMonthlyReport(year, month, null);
    }

    public Map<String, Object> getMonthlyReport(int year, int month, String employeeId) {
        YearMonth ym = YearMonth.of(year, month);
        List<EmployeeExpenseClaim> claims = fetchClaims(ym.atDay(1), ym.atEndOfMonth(), employeeId);
        Map<String, Object> report = buildSummaryReport(claims, year, month);
        if (employeeId != null && !employeeId.isBlank()) {
            report.put("employeeId", employeeId);
        }
        return report;
    }

    public Map<String, Object> getYearlyReport(int year) {
        return getYearlyReport(year, null);
    }

    public Map<String, Object> getYearlyReport(int year, String employeeId) {
        List<EmployeeExpenseClaim> claims = fetchClaims(
                LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31), employeeId);

        Map<Integer, BigDecimal> monthlyPaidTotals = new LinkedHashMap<>();
        for (int m = 1; m <= 12; m++) {
            monthlyPaidTotals.put(m, BigDecimal.ZERO);
        }

        for (EmployeeExpenseClaim claim : claims) {
            if ("PAID".equals(claim.getStatus())) {
                int month = claim.getExpenseDate().getMonthValue();
                monthlyPaidTotals.put(month, monthlyPaidTotals.get(month).add(claim.getAmount()));
            }
        }

        Map<String, Object> report = buildSummaryReport(claims, year, null);
        if (employeeId != null && !employeeId.isBlank()) {
            report.put("employeeId", employeeId);
        }
        report.put("monthlyPaidTotals", monthlyPaidTotals);
        return report;
    }

    public List<Map<String, Object>> getCategorySummary(int year) {
        return getCategorySummary(year, null);
    }

    public List<Map<String, Object>> getCategorySummary(int year, String employeeId) {
        List<EmployeeExpenseClaim> claims = fetchClaims(
                LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31), employeeId);
        return buildCategorySummary(claims);
    }

    public Map<String, Object> getEmployeeReport(String employeeId, int year) {
        List<EmployeeExpenseClaim> claims = fetchClaims(
                LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31), employeeId);
        Map<String, Object> report = buildSummaryReport(claims, year, null);
        report.put("employeeId", employeeId);
        return report;
    }

    private List<EmployeeExpenseClaim> fetchClaims(LocalDate start, LocalDate end, String employeeId) {
        if (employeeId != null && !employeeId.isBlank()) {
            return claimRepository.findByEmployeeIdAndExpenseDateBetween(employeeId, start, end);
        }
        return claimRepository.findByExpenseDateBetween(start, end);
    }

    private Map<String, Object> buildSummaryReport(List<EmployeeExpenseClaim> claims, int year, Integer month) {
        BigDecimal totalClaimed = BigDecimal.ZERO;
        BigDecimal totalPaid = BigDecimal.ZERO;
        BigDecimal totalPending = BigDecimal.ZERO;

        for (EmployeeExpenseClaim claim : claims) {
            if ("REJECTED".equals(claim.getStatus())) {
                continue;
            }
            totalClaimed = totalClaimed.add(claim.getAmount());
            if ("PAID".equals(claim.getStatus())) {
                totalPaid = totalPaid.add(claim.getAmount());
            } else {
                totalPending = totalPending.add(claim.getAmount());
            }
        }

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("departmentName", "EMPLOYEE");
        report.put("year", year);
        if (month != null) {
            report.put("month", month);
        }
        report.put("totalClaimsCount", claims.size());
        report.put("totalClaimedAmount", totalClaimed);
        report.put("totalPaidAmount", totalPaid);
        report.put("totalPendingAmount", totalPending);
        report.put("categoryBreakdown", buildCategorySummary(claims));
        return report;
    }

    private List<Map<String, Object>> buildCategorySummary(List<EmployeeExpenseClaim> claims) {
        Map<String, Map<String, Object>> summaryMap = new LinkedHashMap<>();
        for (String cat : CATEGORIES) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("category", cat);
            row.put("claimCount", 0L);
            row.put("totalClaimedAmount", BigDecimal.ZERO);
            row.put("totalPaidAmount", BigDecimal.ZERO);
            summaryMap.put(cat, row);
        }

        for (EmployeeExpenseClaim claim : claims) {
            if ("REJECTED".equals(claim.getStatus())) {
                continue;
            }
            Map<String, Object> row = summaryMap.get(claim.getCategory());
            if (row == null) {
                continue;
            }
            row.put("claimCount", (Long) row.get("claimCount") + 1L);
            row.put("totalClaimedAmount", ((BigDecimal) row.get("totalClaimedAmount")).add(claim.getAmount()));
            if ("PAID".equals(claim.getStatus())) {
                row.put("totalPaidAmount", ((BigDecimal) row.get("totalPaidAmount")).add(claim.getAmount()));
            }
        }

        return new ArrayList<>(summaryMap.values());
    }
}
