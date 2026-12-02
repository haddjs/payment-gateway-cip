package com.nadirhadd.payment_gateway_cip.controller;


import com.nadirhadd.payment_gateway_cip.dto.request.PaymentRequest;
import com.nadirhadd.payment_gateway_cip.dto.response.PaymentResponse;
import com.nadirhadd.payment_gateway_cip.service.PaymentService;
import com.nadirhadd.payment_gateway_cip.util.TransactionIds;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Payments")
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @Operation(summary = "Create a payment")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Processed (SUCCESS or FAILED, see body)"),
            @ApiResponse(responseCode = "400", description = "Validation error or malformed JSON"),
            @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token")
    })
    @PostMapping
    public ResponseEntity<PaymentResponse> create(@Valid @RequestBody PaymentRequest request) {
        PaymentResponse response = paymentService.createPayment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Fetch a payment from transactionId")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Success fetching a payment"),
            @ApiResponse(responseCode = "400", description = "Invalid transactionId"),
            @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token"),
            @ApiResponse(responseCode = "404", description = "Payment not found")
    })
    @GetMapping("/{id}")
    public PaymentResponse get(@PathVariable String id) {
        return paymentService.getPayment(TransactionIds.parse(id));
    }
}
