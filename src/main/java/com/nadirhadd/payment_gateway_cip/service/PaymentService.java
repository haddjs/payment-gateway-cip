package com.nadirhadd.payment_gateway_cip.service;

import com.nadirhadd.payment_gateway_cip.client.BillerClient;
import com.nadirhadd.payment_gateway_cip.client.CoreBankClient;
import com.nadirhadd.payment_gateway_cip.client.dto.BillerPayRequest;
import com.nadirhadd.payment_gateway_cip.client.dto.BillerPayResponse;
import com.nadirhadd.payment_gateway_cip.client.dto.DebitRequest;
import com.nadirhadd.payment_gateway_cip.client.dto.DebitResponse;
import com.nadirhadd.payment_gateway_cip.dto.request.PaymentRequest;
import com.nadirhadd.payment_gateway_cip.dto.response.PaymentResponse;
import com.nadirhadd.payment_gateway_cip.entity.Transaction;
import com.nadirhadd.payment_gateway_cip.enums.TransactionStatus;
import com.nadirhadd.payment_gateway_cip.repository.TransactionRepository;
import com.nadirhadd.payment_gateway_cip.exceptions.TransactionNotFoundException;
import com.nadirhadd.payment_gateway_cip.util.TransactionIds;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService {
    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private final TransactionRepository transactionRepository;
    private final CoreBankClient coreBankClient;
    private final BillerClient billerClient;

    public PaymentService(TransactionRepository transactionRepository, CoreBankClient coreBankClient, BillerClient billerClient) {
        this.transactionRepository = transactionRepository;
        this.coreBankClient = coreBankClient;
        this.billerClient = billerClient;
    }

    public PaymentResponse createPayment(PaymentRequest request) {
        Optional<Transaction> existing = transactionRepository.findByOrderId(request.orderId());
        if (existing.isPresent()) {
            return toResponse(existing.get(), null);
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

        DebitResponse debit;
        try {
            debit = coreBankClient.debit(new DebitRequest(saved.getAccount(), saved.getAmount()));
        } catch (FeignException ex) {
            log.error("Core banking call failed for order {}", saved.getOrderId(), ex);
            return fail(saved, "Core banking unavailable");
        }

        if (debit == null || !"SUCCESS".equalsIgnoreCase(debit.status())) {
            return fail(saved, debit != null && debit.message() != null ? debit.message() : "Debit failed");
        }

        saved.setCorebankReference(debit.corebankReference());

        BillerPayResponse biller;
        try {
            biller = billerClient.pay(new BillerPayRequest(saved.getOrderId(), saved.getAmount(), toBillerMethod(saved.getPaymentMethod())));
        } catch (FeignException ex) {
            log.error("Biller call failed for payment {}", saved.getOrderId(), ex);
            return fail(saved, "Biller unavailable");
        }

        if (biller == null || !"SUCCESS".equalsIgnoreCase(biller.status())) {
            return fail(saved, biller != null && biller.message() != null ? biller.message() : "Biller failed");
        }

        saved.setBillerReference(biller.billerReference());
        saved.setStatus(TransactionStatus.SUCCESS);
        transactionRepository.save(saved);

        return toResponse(saved, null);
    }

    public PaymentResponse getPayment(UUID id) {
        Transaction transaction = transactionRepository.findById(id).orElseThrow(() -> new TransactionNotFoundException(id));
        return toResponse(transaction, null);
    }

    private PaymentResponse toResponse(Transaction t, String message) {
        return new PaymentResponse(
                TransactionIds.format(t.getId()),
                t.getOrderId(),
                t.getStatus(),
                t.getCorebankReference(),
                t.getBillerReference(),
                message
        );
    }

    private PaymentResponse fail(Transaction t, String message) {
        t.setStatus(TransactionStatus.FAILED);
        transactionRepository.save(t);
        return toResponse(t, message);
    }

    private String toBillerMethod(String paymentMethod) {
        if ("VIRTUAL_ACCOUNT".equals(paymentMethod)) {
            return "VA";
        } else {
            return paymentMethod;
        }
    }
}
