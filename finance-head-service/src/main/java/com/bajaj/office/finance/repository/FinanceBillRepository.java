package com.bajaj.office.finance.repository;

import com.bajaj.office.finance.entity.FinanceBill;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface FinanceBillRepository extends JpaRepository<FinanceBill, Long> {

    List<FinanceBill> findByStatusOrderByBillDateDescIdDesc(String status);

    List<FinanceBill> findBySourceDepartmentAndBillDateBetween(
            String department, LocalDate startDate, LocalDate endDate);

    List<FinanceBill> findByBillDateBetween(LocalDate startDate, LocalDate endDate);

    boolean existsBySourceDepartmentAndSourceReferenceCode(
            String sourceDepartment, String sourceReferenceCode);

    boolean existsByPaymentReference(String paymentReference);
}
