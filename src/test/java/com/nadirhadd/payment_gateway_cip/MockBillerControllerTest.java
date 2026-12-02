package com.nadirhadd.payment_gateway_cip;

import com.nadirhadd.payment_gateway_cip.client.dto.BillerPayRequest;
import com.nadirhadd.payment_gateway_cip.client.dto.BillerPayResponse;
import com.nadirhadd.payment_gateway_cip.mock.MockBillerController;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class MockBillerControllerTest {

    private final MockBillerController controller = new MockBillerController();

    @Test
    void pay_billerReject_fails() {
        BillerPayResponse response = controller.pay(new BillerPayRequest("INV-1001-FAIL", new BigDecimal("250000"), "VIRTUAL_ACCOUNT"));

        assertEquals("FAILED", response.status());
        assertEquals("Biller rejected the payment", response.message());
        assertNull(response.billerReference());
    }

    @Test
    void pay_errorPayment_throwsInternalServerError() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.pay(new BillerPayRequest("INV-1002-ERROR", new BigDecimal("250000"), "VIRTUAL_ACCOUNT")));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatusCode());
    }

    @Test
    void pay_success() {
        BillerPayResponse response = controller.pay(new BillerPayRequest("INV-1003", new BigDecimal("250000"), "VIRTUAL_ACCOUNT"));

        assertEquals("SUCCESS", response.status());
        assertNotNull(response.billerReference());
        assertTrue(response.billerReference().startsWith("BILLER"));
        assertNull(response.message());
    }
}
