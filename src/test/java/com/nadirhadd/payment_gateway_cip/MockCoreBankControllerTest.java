package com.nadirhadd.payment_gateway_cip;

import com.nadirhadd.payment_gateway_cip.client.dto.DebitRequest;
import com.nadirhadd.payment_gateway_cip.client.dto.DebitResponse;
import com.nadirhadd.payment_gateway_cip.mock.MockCoreBankController;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class MockCoreBankControllerTest {

    private final MockCoreBankController controller = new MockCoreBankController();

    @Test
    void debit_negativeAmount_fails() {
        DebitResponse response = controller.debit(new DebitRequest("1234567890", new BigDecimal("-5")));

        assertEquals("FAILED", response.status());
        assertEquals("Invalid amount", response.message());
        assertNull(response.corebankReference());
    }

    @Test
    void debit_zeroAmount_fails() {
        DebitResponse response = controller.debit(new DebitRequest("1234567890", new BigDecimal("0")));

        assertEquals("FAILED", response.status());
        assertEquals("Invalid amount", response.message());
        assertNull(response.corebankReference());
    }

    @Test
    void debit_nullAmount_fails() {
        DebitResponse response = controller.debit( new DebitRequest("1234567890", null));

        assertEquals("FAILED", response.status());
        assertEquals("Invalid amount", response.message());
        assertNull(response.corebankReference());
    }

    @Test
    void debit_insufficientBalance_fails() {
        DebitResponse response = controller.debit(new DebitRequest("1234567890", new BigDecimal("600000")));

        assertEquals("FAILED", response.status());
        assertEquals("Insufficient balance", response.message());
        assertNull(response.corebankReference());
    }

    @Test
    void debit_success() {
        DebitResponse response = controller.debit(new DebitRequest("1234567890", new BigDecimal("250000")));

        assertEquals("SUCCESS", response.status());
        assertNotNull(response.corebankReference());
        assertTrue(response.corebankReference().startsWith("CB"));
        assertNull(response.message());
    }
}
