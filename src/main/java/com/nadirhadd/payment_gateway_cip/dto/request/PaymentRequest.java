package com.nadirhadd.payment_gateway_cip.dto.request;

import com.nadirhadd.payment_gateway_cip.enums.PaymentChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record PaymentRequest (
    @NotBlank @Size(max = 64) String orderId,
    @NotNull PaymentChannel channel,
    @NotNull @Positive BigDecimal amount,
    @NotBlank String account,
    @Size(min = 3, max = 3) String currency,
    @NotBlank String paymentMethod
) {}