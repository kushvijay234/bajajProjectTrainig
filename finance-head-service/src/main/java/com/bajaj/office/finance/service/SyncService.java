package com.bajaj.office.finance.service;

import com.bajaj.office.finance.entity.FinanceBill;
import com.bajaj.office.finance.repository.FinanceBillRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fetches expenses from all 3 department microservices (forwarding the JWT header):
 * - employee-expense-service (port 8081)
 * - hr-expense-service       (port 8082)
 * - admin-expense-service    (port 8083)
 */
@Service
public class SyncService {

    private final FinanceBillService billService;
    private final FinanceBillRepository billRepository;
    private final RestClient restClient;

    @Value("${app.services.employee.url:http://localhost:8081}")
    private String employeeServiceUrl;

    @Value("${app.services.hr.url:http://localhost:8082}")
    private String hrServiceUrl;

    @Value("${app.services.admin.url:http://localhost:8083}")
    private String adminServiceUrl;

    public SyncService(FinanceBillService billService, FinanceBillRepository billRepository) {
        this.billService = billService;
        this.billRepository = billRepository;
        this.restClient = RestClient.create();
    }

    public Map<String, Object> syncAdminExpenses(String authHeader) {
        String url = adminServiceUrl + "/api/v1/admin/expenses";
        List<Map<String, Object>> expenses = fetchList(url, "Admin Expense Service", authHeader);

        int imported = 0;
        int skipped = 0;
        List<String> importedCodes = new ArrayList<>();

        for (Map<String, Object> ext : expenses) {
            String expenseCode = ext.get("expenseCode") != null ? String.valueOf(ext.get("expenseCode")) : null;
            if (expenseCode != null
                    && billRepository.existsBySourceDepartmentAndSourceReferenceCode("ADMIN", expenseCode)) {
                skipped++;
                continue;
            }

            FinanceBill bill = new FinanceBill();
            bill.setSourceDepartment("ADMIN");
            bill.setSourceReferenceCode(expenseCode);
            bill.setSourceExpenseId(ext.get("id") != null ? Long.valueOf(String.valueOf(ext.get("id"))) : null);
            bill.setTitle(String.valueOf(ext.get("title")));
            bill.setDescription(String.valueOf(ext.get("purpose")));
            bill.setCategory(ext.get("category") != null ? String.valueOf(ext.get("category")).toUpperCase() : "MISCELLANEOUS");
            bill.setSubmittedBy(ext.get("requestedBy") != null ? String.valueOf(ext.get("requestedBy")) : "Admin Department");
            bill.setAmount(new BigDecimal(String.valueOf(ext.get("amount"))));
            bill.setBillDate(LocalDate.parse(String.valueOf(ext.get("expenseDate"))));

            FinanceBill created = billService.createSyncedBill(bill,
                    "Synced from admin-expense-service (" + expenseCode + ")");
            imported++;
            importedCodes.add(created.getBillCode());
        }

        return buildResult("ADMIN", expenses.size(), imported, skipped, importedCodes);
    }

    public Map<String, Object> syncEmployeeClaims(String authHeader) {
        String url = employeeServiceUrl + "/api/v1/employee/claims";
        List<Map<String, Object>> claims = fetchList(url, "Employee Expense Service", authHeader);

        int imported = 0;
        int skipped = 0;
        int skippedPending = 0;
        List<String> importedCodes = new ArrayList<>();

        for (Map<String, Object> ext : claims) {
            String status = ext.get("status") != null ? String.valueOf(ext.get("status")).toUpperCase() : "";
            boolean readyForFinance = "HR_ADMIN_APPROVED".equals(status)
                    || "FINANCE_VERIFIED".equals(status)
                    || "APPROVED".equals(status)
                    || "PAID".equals(status);
            if (!readyForFinance) {
                skippedPending++;
                continue;
            }

            String claimCode = ext.get("claimCode") != null ? String.valueOf(ext.get("claimCode")) : null;
            if (claimCode != null
                    && billRepository.existsBySourceDepartmentAndSourceReferenceCode("EMPLOYEE", claimCode)) {
                skipped++;
                continue;
            }

            FinanceBill bill = new FinanceBill();
            bill.setSourceDepartment("EMPLOYEE");
            bill.setSourceReferenceCode(claimCode);
            bill.setSourceExpenseId(ext.get("id") != null ? Long.valueOf(String.valueOf(ext.get("id"))) : null);
            bill.setTitle(String.valueOf(ext.get("title")));
            bill.setDescription(String.valueOf(ext.get("businessPurpose")));
            bill.setCategory(mapEmployeeCategory(ext.get("category") != null ? String.valueOf(ext.get("category")) : null));
            bill.setSubmittedBy(ext.get("employeeName") != null ? String.valueOf(ext.get("employeeName")) : "Employee");
            bill.setAmount(new BigDecimal(String.valueOf(ext.get("amount"))));
            bill.setBillDate(LocalDate.parse(String.valueOf(ext.get("expenseDate"))));

            FinanceBill created = billService.createSyncedBill(bill,
                    "Synced from employee-expense-service (" + claimCode + ")");
            imported++;
            importedCodes.add(created.getBillCode());
        }

        Map<String, Object> result = buildResult("EMPLOYEE", claims.size(), imported, skipped, importedCodes);
        result.put("skippedAwaitingHrAdminCount", skippedPending);
        return result;
    }

    public Map<String, Object> syncHrExpenses(String authHeader) {
        String url = hrServiceUrl + "/api/v1/hr/expenses";
        List<Map<String, Object>> expenses = fetchList(url, "HR Expense Service", authHeader);

        int imported = 0;
        int skipped = 0;
        List<String> importedCodes = new ArrayList<>();

        for (Map<String, Object> ext : expenses) {
            String expenseCode = ext.get("expenseCode") != null ? String.valueOf(ext.get("expenseCode")) : null;
            if (expenseCode != null
                    && billRepository.existsBySourceDepartmentAndSourceReferenceCode("HR", expenseCode)) {
                skipped++;
                continue;
            }

            FinanceBill bill = new FinanceBill();
            bill.setSourceDepartment("HR");
            bill.setSourceReferenceCode(expenseCode);
            bill.setSourceExpenseId(ext.get("id") != null ? Long.valueOf(String.valueOf(ext.get("id"))) : null);
            bill.setTitle(String.valueOf(ext.get("title")));
            bill.setDescription(String.valueOf(ext.get("purpose")));
            bill.setCategory(mapHrCategory(ext.get("category") != null ? String.valueOf(ext.get("category")) : null));
            bill.setSubmittedBy(ext.get("requestedBy") != null ? String.valueOf(ext.get("requestedBy")) : "HR Department");
            bill.setAmount(new BigDecimal(String.valueOf(ext.get("amount"))));
            bill.setBillDate(LocalDate.parse(String.valueOf(ext.get("expenseDate"))));

            FinanceBill created = billService.createSyncedBill(bill,
                    "Synced from hr-expense-service (" + expenseCode + ")");
            imported++;
            importedCodes.add(created.getBillCode());
        }

        return buildResult("HR", expenses.size(), imported, skipped, importedCodes);
    }

    private List<Map<String, Object>> fetchList(String url, String serviceName, String authHeader) {
        try {
            var requestSpec = restClient.get().uri(url);
            if (authHeader != null && !authHeader.isBlank()) {
                requestSpec = requestSpec.header("Authorization", authHeader);
            }
            List<Map<String, Object>> fetched = requestSpec
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return (fetched != null) ? fetched : List.of();
        } catch (Exception ex) {
            throw new RuntimeException("Could not reach " + serviceName + " at " + url + ": " + ex.getMessage());
        }
    }

    private String mapEmployeeCategory(String rawCategory) {
        if (rawCategory == null) return "EMPLOYEE_EXPENSES";
        String upper = rawCategory.toUpperCase();
        return ("OFFICIAL_TRAVEL".equals(upper) || "LOCAL_CONVEYANCE".equals(upper))
                ? "TRAVEL" : "EMPLOYEE_EXPENSES";
    }

    private String mapHrCategory(String rawCategory) {
        if (rawCategory == null) return "EMPLOYEE_WELFARE";
        String upper = rawCategory.toUpperCase();
        return ("EMPLOYEE_ENGAGEMENT".equals(upper) || "RECOGNITION_REWARDS".equals(upper))
                ? "EMPLOYEE_WELFARE" : upper;
    }

    private Map<String, Object> buildResult(String department, int fetched, int imported, int skipped, List<String> codes) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sourceDepartment", department);
        result.put("fetchedCount", fetched);
        result.put("importedCount", imported);
        result.put("skippedExistingCount", skipped);
        result.put("importedBillCodes", codes);
        return result;
    }
}
