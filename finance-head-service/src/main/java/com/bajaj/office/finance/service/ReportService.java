package com.bajaj.office.finance.service;

import com.bajaj.office.finance.entity.DepartmentBudget;
import com.bajaj.office.finance.entity.FinanceBill;
import com.bajaj.office.finance.repository.DepartmentBudgetRepository;
import com.bajaj.office.finance.repository.FinanceBillRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@Service
public class ReportService {

    private static final List<String> DEPARTMENTS = List.of("EMPLOYEE", "HR", "ADMIN");
    private static final List<String> CATEGORIES = List.of(
            "OFFICE_RENT", "UTILITIES", "STATIONERY", "MAINTENANCE",
            "IT_EXPENSES", "HOUSEKEEPING", "SECURITY", "ADMINISTRATIVE",
            "TRAVEL", "EMPLOYEE_EXPENSES",
            "RECRUITMENT", "TRAINING_DEVELOPMENT", "EMPLOYEE_WELFARE",
            "EMPLOYEE_ONBOARDING", "PAYROLL_ADMINISTRATION",
            "MISCELLANEOUS"
    );

    private final FinanceBillRepository billRepository;
    private final DepartmentBudgetRepository budgetRepository;
    private final BudgetService budgetService;

    public ReportService(FinanceBillRepository billRepository,
                         DepartmentBudgetRepository budgetRepository,
                         BudgetService budgetService) {
        this.billRepository = billRepository;
        this.budgetRepository = budgetRepository;
        this.budgetService = budgetService;
    }

    /** Consolidated monthly report across EMPLOYEE, HR, and ADMIN. */
    public Map<String, Object> getMonthlyReport(int year, int month) {
        YearMonth ym = YearMonth.of(year, month);
        List<FinanceBill> bills = billRepository.findByBillDateBetween(ym.atDay(1), ym.atEndOfMonth());

        BigDecimal totalSubmitted = BigDecimal.ZERO;
        BigDecimal totalPending = BigDecimal.ZERO;
        BigDecimal totalApproved = BigDecimal.ZERO;
        BigDecimal totalPaid = BigDecimal.ZERO;

        for (FinanceBill bill : bills) {
            if ("REJECTED".equals(bill.getStatus())) {
                continue;
            }
            totalSubmitted = totalSubmitted.add(bill.getAmount());
            if ("PENDING_APPROVAL".equals(bill.getStatus())) {
                totalPending = totalPending.add(bill.getAmount());
            } else if ("APPROVED".equals(bill.getStatus())) {
                totalApproved = totalApproved.add(bill.getAmount());
            } else if ("PAID".equals(bill.getStatus())) {
                totalPaid = totalPaid.add(bill.getAmount());
            }
        }

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("year", year);
        report.put("month", month);
        report.put("totalBillsCount", bills.size());
        report.put("totalSubmittedAmount", totalSubmitted);
        report.put("totalPendingAmount", totalPending);
        report.put("totalApprovedAmount", totalApproved);
        report.put("totalPaidAmount", totalPaid);
        report.put("departmentBreakdown", buildDepartmentSummaries(bills, year));
        report.put("categoryBreakdown", buildCategorySummary(bills));
        return report;
    }

    /** Consolidated yearly report across all 3 departments with monthly trend and budget utilization. */
    public Map<String, Object> getYearlyReport(int year) {
        List<FinanceBill> bills = billRepository.findByBillDateBetween(
                LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));

        Map<Integer, BigDecimal> monthlyPaidTotals = initializeMonthlyMap();
        BigDecimal totalPaid = BigDecimal.ZERO;

        for (FinanceBill bill : bills) {
            if ("PAID".equals(bill.getStatus())) {
                int month = bill.getBillDate().getMonthValue();
                monthlyPaidTotals.put(month, monthlyPaidTotals.get(month).add(bill.getAmount()));
                totalPaid = totalPaid.add(bill.getAmount());
            }
        }

        List<DepartmentBudget> budgets = budgetRepository.findByBudgetYearOrderByDepartmentAsc(year);
        BigDecimal totalAllocated = BigDecimal.ZERO;
        BigDecimal totalSpent = BigDecimal.ZERO;
        for (DepartmentBudget b : budgets) {
            totalAllocated = totalAllocated.add(b.getAllocatedAmount());
            totalSpent = totalSpent.add(b.getSpentAmount());
        }

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("year", year);
        report.put("totalAllocatedBudget", totalAllocated);
        report.put("totalSpentAmount", totalSpent);
        report.put("totalAvailableBudget", totalAllocated.subtract(totalSpent));
        report.put("overallUtilizationPercent", budgetService.calculatePercent(totalSpent, totalAllocated));
        report.put("totalBillsCount", bills.size());
        report.put("totalPaidAmount", totalPaid);
        report.put("monthlyPaidTotals", monthlyPaidTotals);
        report.put("departmentBreakdown", buildDepartmentSummaries(bills, year));
        report.put("categoryBreakdown", buildCategorySummary(bills));
        return report;
    }

    /** Detailed yearly report for a single department (EMPLOYEE, HR, or ADMIN). */
    public Map<String, Object> getDepartmentReport(String department, int year) {
        String dept = department.toUpperCase();
        List<FinanceBill> bills = billRepository.findBySourceDepartmentAndBillDateBetween(
                dept, LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));

        Map<Integer, BigDecimal> monthlyPaidTotals = initializeMonthlyMap();
        for (FinanceBill bill : bills) {
            if ("PAID".equals(bill.getStatus())) {
                int month = bill.getBillDate().getMonthValue();
                monthlyPaidTotals.put(month, monthlyPaidTotals.get(month).add(bill.getAmount()));
            }
        }

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("department", dept);
        report.put("year", year);
        report.put("summary", buildSingleDepartmentSummary(dept, bills, year));
        report.put("monthlyPaidTotals", monthlyPaidTotals);
        report.put("categoryBreakdown", buildCategorySummary(bills));
        return report;
    }

    /** Category-wise spending summary across all departments (or filtered by one department). */
    public List<Map<String, Object>> getCategorySummary(int year, String department) {
        LocalDate start = LocalDate.of(year, 1, 1);
        LocalDate end = LocalDate.of(year, 12, 31);
        List<FinanceBill> bills = (department != null && !department.isBlank())
                ? billRepository.findBySourceDepartmentAndBillDateBetween(department.toUpperCase(), start, end)
                : billRepository.findByBillDateBetween(start, end);
        return buildCategorySummary(bills);
    }

    /** Executive dashboard summary for Finance Head across all modules. */
    public Map<String, Object> getDashboard(int year) {
        List<FinanceBill> bills = billRepository.findByBillDateBetween(
                LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));

        long pendingCount = 0;
        BigDecimal pendingAmount = BigDecimal.ZERO;
        long approvedCount = 0;
        BigDecimal approvedAmount = BigDecimal.ZERO;
        long rejectedCount = 0;
        long paidCount = 0;
        BigDecimal paidAmount = BigDecimal.ZERO;

        for (FinanceBill bill : bills) {
            switch (bill.getStatus()) {
                case "PENDING_APPROVAL" -> {
                    pendingCount++;
                    pendingAmount = pendingAmount.add(bill.getAmount());
                }
                case "APPROVED" -> {
                    approvedCount++;
                    approvedAmount = approvedAmount.add(bill.getAmount());
                }
                case "REJECTED" -> rejectedCount++;
                case "PAID" -> {
                    paidCount++;
                    paidAmount = paidAmount.add(bill.getAmount());
                }
            }
        }

        List<DepartmentBudget> budgets = budgetRepository.findByBudgetYearOrderByDepartmentAsc(year);
        BigDecimal totalAllocated = BigDecimal.ZERO;
        BigDecimal totalSpent = BigDecimal.ZERO;
        for (DepartmentBudget b : budgets) {
            totalAllocated = totalAllocated.add(b.getAllocatedAmount());
            totalSpent = totalSpent.add(b.getSpentAmount());
        }

        Map<String, Object> dashboard = new LinkedHashMap<>();
        dashboard.put("year", year);
        dashboard.put("totalBills", bills.size());
        dashboard.put("pendingApprovalCount", pendingCount);
        dashboard.put("pendingApprovalAmount", pendingAmount);
        dashboard.put("approvedAwaitingPaymentCount", approvedCount);
        dashboard.put("approvedAwaitingPaymentAmount", approvedAmount);
        dashboard.put("rejectedCount", rejectedCount);
        dashboard.put("paidCount", paidCount);
        dashboard.put("totalPaidAmount", paidAmount);
        dashboard.put("totalAllocatedBudget", totalAllocated);
        dashboard.put("totalAvailableBudget", totalAllocated.subtract(totalSpent));
        dashboard.put("overallUtilizationPercent", budgetService.calculatePercent(totalSpent, totalAllocated));
        dashboard.put("departments", buildDepartmentSummaries(bills, year));
        return dashboard;
    }

    private List<Map<String, Object>> buildDepartmentSummaries(List<FinanceBill> bills, int year) {
        List<Map<String, Object>> summaries = new ArrayList<>();
        for (String dept : DEPARTMENTS) {
            List<FinanceBill> deptBills = bills.stream()
                    .filter(b -> dept.equalsIgnoreCase(b.getSourceDepartment()))
                    .toList();
            summaries.add(buildSingleDepartmentSummary(dept, deptBills, year));
        }
        return summaries;
    }

    private Map<String, Object> buildSingleDepartmentSummary(String dept, List<FinanceBill> bills, int year) {
        long pending = 0, approved = 0, rejected = 0, paid = 0;
        BigDecimal totalSubmitted = BigDecimal.ZERO;
        BigDecimal pendingAmt = BigDecimal.ZERO;
        BigDecimal approvedAmt = BigDecimal.ZERO;
        BigDecimal paidAmt = BigDecimal.ZERO;

        for (FinanceBill bill : bills) {
            if (!"REJECTED".equals(bill.getStatus())) {
                totalSubmitted = totalSubmitted.add(bill.getAmount());
            }
            switch (bill.getStatus()) {
                case "PENDING_APPROVAL" -> {
                    pending++;
                    pendingAmt = pendingAmt.add(bill.getAmount());
                }
                case "APPROVED" -> {
                    approved++;
                    approvedAmt = approvedAmt.add(bill.getAmount());
                }
                case "REJECTED" -> rejected++;
                case "PAID" -> {
                    paid++;
                    paidAmt = paidAmt.add(bill.getAmount());
                }
            }
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("department", dept);
        summary.put("totalBills", bills.size());
        summary.put("pendingBills", pending);
        summary.put("approvedBills", approved);
        summary.put("rejectedBills", rejected);
        summary.put("paidBills", paid);
        summary.put("totalSubmittedAmount", totalSubmitted);
        summary.put("pendingAmount", pendingAmt);
        summary.put("approvedAmount", approvedAmt);
        summary.put("paidAmount", paidAmt);

        Optional<DepartmentBudget> budgetOpt = budgetRepository.findByDepartmentAndBudgetYear(dept, year);
        if (budgetOpt.isPresent()) {
            DepartmentBudget budget = budgetOpt.get();
            summary.put("allocatedBudget", budget.getAllocatedAmount());
            summary.put("availableBudget", budget.getAvailableAmount());
            summary.put("budgetUtilizationPercent", budget.getUtilizationPercent());
        } else {
            summary.put("allocatedBudget", BigDecimal.ZERO);
            summary.put("availableBudget", BigDecimal.ZERO);
            summary.put("budgetUtilizationPercent", BigDecimal.ZERO);
        }
        return summary;
    }

    private List<Map<String, Object>> buildCategorySummary(List<FinanceBill> bills) {
        Map<String, Map<String, Object>> map = new LinkedHashMap<>();
        for (String cat : CATEGORIES) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("category", cat);
            row.put("billCount", 0L);
            row.put("totalSubmittedAmount", BigDecimal.ZERO);
            row.put("totalPaidAmount", BigDecimal.ZERO);
            map.put(cat, row);
        }

        for (FinanceBill bill : bills) {
            if ("REJECTED".equals(bill.getStatus())) {
                continue;
            }
            Map<String, Object> row = map.get(bill.getCategory());
            if (row == null) {
                continue;
            }
            row.put("billCount", (Long) row.get("billCount") + 1L);
            row.put("totalSubmittedAmount", ((BigDecimal) row.get("totalSubmittedAmount")).add(bill.getAmount()));
            if ("PAID".equals(bill.getStatus())) {
                row.put("totalPaidAmount", ((BigDecimal) row.get("totalPaidAmount")).add(bill.getAmount()));
            }
        }

        return new ArrayList<>(map.values());
    }

    private Map<Integer, BigDecimal> initializeMonthlyMap() {
        Map<Integer, BigDecimal> map = new LinkedHashMap<>();
        for (int m = 1; m <= 12; m++) {
            map.put(m, BigDecimal.ZERO);
        }
        return map;
    }
}
