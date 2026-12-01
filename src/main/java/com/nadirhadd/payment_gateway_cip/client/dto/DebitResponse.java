package com.nadirhadd.payment_gateway_cip.client.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DebitResponse (String corebankReference, String status, String message) {}
