package com.nadirhadd.payment_gateway_cip.controller;


import com.nadirhadd.payment_gateway_cip.dto.request.PaymentRequest;
import com.nadirhadd.payment_gateway_cip.dto.response.PaymentResponse;
import com.nadirhadd.payment_gateway_cip.service.PaymentService;
import com.nadirhadd.payment_gateway_cip.util.TransactionIds;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> create(@Valid @RequestBody PaymentRequest request) {
        PaymentResponse response = paymentService.createPayment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public PaymentResponse get(@PathVariable String id) {
        return paymentService.getPayment(TransactionIds.parse(id));
    }
}
