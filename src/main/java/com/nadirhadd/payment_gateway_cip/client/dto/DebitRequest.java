package com.nadirhadd.payment_gateway_cip.client.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DebitRequest (String account, BigDecimal amount) {}
