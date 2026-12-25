package com.bajaj.office.finance.service;

import com.bajaj.office.finance.entity.ApprovalAuditLog;
import com.bajaj.office.finance.entity.FinanceBill;
import com.bajaj.office.finance.repository.ApprovalAuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditLogService {

    private final ApprovalAuditLogRepository auditLogRepository;

    public AuditLogService(ApprovalAuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void log(FinanceBill bill, String action, String actionBy, String remarks) {
        ApprovalAuditLog log = new ApprovalAuditLog();
        log.setBill(bill);
        log.setAction(action);
        log.setActionBy(actionBy);
        log.setSourceDepartment(bill.getSourceDepartment());
        log.setAmount(bill.getAmount());
        log.setRemarks(remarks);
        auditLogRepository.save(log);
    }

    public List<ApprovalAuditLog> getLogsByBill(Long billId) {
        return auditLogRepository.findByBill_IdOrderByIdAsc(billId);
    }

    public List<ApprovalAuditLog> getAllLogs(String department, String action) {
        List<ApprovalAuditLog> logs;
        if (department != null && !department.isBlank()) {
            logs = auditLogRepository.findBySourceDepartmentOrderByActionAtDescIdDesc(department.toUpperCase());
        } else if (action != null && !action.isBlank()) {
            logs = auditLogRepository.findByActionOrderByActionAtDescIdDesc(action.toUpperCase());
        } else {
            logs = auditLogRepository.findAllByOrderByActionAtDescIdDesc();
        }
        return logs.stream()
                .filter(l -> department == null || department.equalsIgnoreCase(l.getSourceDepartment()))
                .filter(l -> action == null || action.equalsIgnoreCase(l.getAction()))
                .toList();
    }
}
