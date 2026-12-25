package com.bajaj.office.employee.repository;

import com.bajaj.office.employee.entity.ClaimPayment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClaimPaymentRepository extends JpaRepository<ClaimPayment, Long> {

    boolean existsByPaymentReference(String paymentReference);
}
