package com.bajaj.office.admin.repository;

import com.bajaj.office.admin.entity.PaymentRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PaymentRecordRepository extends JpaRepository<PaymentRecord, Long> {

    boolean existsByPaymentReference(String paymentReference);

    Optional<PaymentRecord> findByExpenseId(Long expenseId);
}
