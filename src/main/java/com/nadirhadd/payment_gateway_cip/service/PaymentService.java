package com.nadirhadd.payment_gateway_cip.service;

import com.nadirhadd.payment_gateway_cip.dto.request.PaymentRequest;
import com.nadirhadd.payment_gateway_cip.dto.response.PaymentResponse;
import com.nadirhadd.payment_gateway_cip.entity.Transaction;
import com.nadirhadd.payment_gateway_cip.repository.TransactionRepository;
import com.nadirhadd.payment_gateway_cip.exceptions.TransactionNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService {
    private final TransactionRepository transactionRepository;

    public PaymentService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    public PaymentResponse createPayment(PaymentRequest request) {
        Optional<Transaction> existing = transactionRepository.findByOrderId(request.orderId());
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }

        String currency = request.currency() != null ? request.currency() : "IDR";

        Transaction transaction = new Transaction(
                request.orderId(),
                request.channel(),
                request.amount(),
                request.account(),
                currency,
                request.paymentMethod()
        );

        Transaction saved = transactionRepository.save(transaction);
        return toResponse(saved);
    }

    public PaymentResponse getPayment(UUID id) {
        Transaction transaction = transactionRepository.findById(id).orElseThrow(() -> new TransactionNotFoundException(id));
        return toResponse(transaction);
    }

    private PaymentResponse toResponse(Transaction t) {
        return new PaymentResponse(
                t.getId(),
                t.getOrderId(),
                t.getStatus(),
                t.getCorebankReference(),
                t.getBillerReference(),
                null
        );
    }
}
