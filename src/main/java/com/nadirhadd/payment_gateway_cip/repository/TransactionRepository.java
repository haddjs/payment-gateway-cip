package com.nadirhadd.payment_gateway_cip.repository;

import com.nadirhadd.payment_gateway_cip.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<Transaction, UUID> {
    Optional<Transaction> findByOrderId(String orderId);
}
