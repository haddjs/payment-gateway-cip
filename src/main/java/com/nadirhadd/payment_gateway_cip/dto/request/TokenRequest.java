package com.nadirhadd.payment_gateway_cip.dto.request;

import jakarta.validation.constraints.NotBlank;

public record TokenRequest(
        @NotBlank String clientId,
        @NotBlank String clientSecret
) {
}
