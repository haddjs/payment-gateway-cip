package com.nadirhadd.payment_gateway_cip;

import com.nadirhadd.payment_gateway_cip.util.TransactionIds;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;

class TransactionIdsTest {

    @Test
    void format_thenParse_returnsSameId() {
        UUID id = UUID.randomUUID();
        assertEquals(id, TransactionIds.parse(TransactionIds.format(id)));
    }

    @Test
    void format_null_returnsNull() {
        assertNull(TransactionIds.format(null));
    }

    @Test
    void format_bareUuid_returnsId() {
        UUID id = UUID.randomUUID();
        assertEquals(id, TransactionIds.parse(id.toString()));
    }

    @Test
    void parse_lowercasePrefix_returnsId() {
        UUID id = UUID.randomUUID();
        assertEquals(id, TransactionIds.parse("tx" + id));
    }

    @Test
    void parse_prefixOnly_throwsBadRequest() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> TransactionIds.parse("TX"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void parse_invalid_throwsBadRequest() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> TransactionIds.parse("abc"));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }
}
