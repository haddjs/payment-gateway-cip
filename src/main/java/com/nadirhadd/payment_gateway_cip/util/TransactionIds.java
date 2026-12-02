package com.nadirhadd.payment_gateway_cip.util;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

public final class TransactionIds {

    private static final String PREFIX = "TX";

    private TransactionIds() {}

    public static String format(UUID id) {
        return id == null ? null : PREFIX + id;
    }

    public static UUID parse(String transactionId) {
        String raw = transactionId;
        if (raw.regionMatches(true, 0, PREFIX, 0, PREFIX.length())) {
            raw = raw.substring(PREFIX.length());
        }

        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid transaction id");
        }
    }
}
