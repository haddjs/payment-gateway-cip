package com.nadirhadd.payment_gateway_cip.client.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record BillerPayResponse (String billerReference, String status, String message) {}
