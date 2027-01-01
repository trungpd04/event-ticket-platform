package com.trungpd.eventticketprocess.repository;

import com.trungpd.eventticketprocess.domain.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {
    boolean existsByExternalTransactionIdAndProvider(String externalTransactionId, String provider);
}
