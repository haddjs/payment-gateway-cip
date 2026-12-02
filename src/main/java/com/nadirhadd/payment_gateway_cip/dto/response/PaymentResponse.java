package com.nadirhadd.payment_gateway_cip.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.nadirhadd.payment_gateway_cip.enums.TransactionStatus;


@JsonInclude(JsonInclude.Include.NON_NULL)
public record PaymentResponse (
    String transactionId,
    String orderId,
    TransactionStatus status,
    String corebankReference,
    String billerReference,
    String message
) {}