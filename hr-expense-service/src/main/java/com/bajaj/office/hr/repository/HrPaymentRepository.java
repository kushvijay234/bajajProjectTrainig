package com.bajaj.office.hr.repository;

import com.bajaj.office.hr.entity.HrPayment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HrPaymentRepository extends JpaRepository<HrPayment, Long> {

    boolean existsByPaymentReference(String paymentReference);
}
