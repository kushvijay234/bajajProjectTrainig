package com.bajaj.office.finance.repository;

import com.bajaj.office.finance.entity.ApprovalAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ApprovalAuditLogRepository extends JpaRepository<ApprovalAuditLog, Long> {

    List<ApprovalAuditLog> findByBill_IdOrderByIdAsc(Long billId);

    List<ApprovalAuditLog> findBySourceDepartmentOrderByActionAtDescIdDesc(String sourceDepartment);

    List<ApprovalAuditLog> findByActionOrderByActionAtDescIdDesc(String action);

    List<ApprovalAuditLog> findAllByOrderByActionAtDescIdDesc();
}
