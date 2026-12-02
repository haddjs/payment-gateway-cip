package com.nadirhadd.payment_gateway_cip;

import com.nadirhadd.payment_gateway_cip.entity.Transaction;
import com.nadirhadd.payment_gateway_cip.enums.TransactionStatus;
import com.nadirhadd.payment_gateway_cip.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
        properties = {
                "server.port=18080",
                "clients.corebank.url=http://localhost:18080",
                "clients.biller.url=http://localhost:18080"
        })

@Testcontainers
class PaymentFlowIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16");

    @Autowired TransactionRepository transactionRepository;

    private final RestClient client = RestClient.builder()
            .baseUrl("http://localhost:18080")
            .defaultStatusHandler(HttpStatusCode::isError, (req, res) -> {})
            .build();

    private String token() {
        Map<?, ?> body = client.post().uri("/api/auth/token")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("clientId", "mobile-banking", "clientSecret", "demo-secret"))
                .retrieve().body(Map.class);
        return (String) body.get("access_token");
    }

    private ResponseEntity<Map> postPayment(String token, String orderId, int amount) {
        Map<String, Object> body = Map.of("orderId", orderId, "channel", "MOBILE_BANKING",
                "amount", amount, "account", "1234567890", "paymentMethod", "VIRTUAL_ACCOUNT");
        return client.post().uri("/api/payments")
                .headers(h -> { if (token != null) h.setBearerAuth(token); })
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve().toEntity(Map.class);
    }

    @Test
    void payment_withoutToken_returns401() {
        ResponseEntity<Map> response = postPayment(null, "IT-1000", 250000);
        assertEquals(401, response.getStatusCode().value());
        assertEquals(401, response.getBody().get("status"));
        assertEquals("Unauthorized", response.getBody().get("error"));
    }

    @Test
    void payment_happyPath_succeedsAndIsStored() {
        ResponseEntity<Map> response = postPayment(token(), "IT-1000", 250000);

        assertEquals(201, response.getStatusCode().value());
        assertEquals("SUCCESS", response.getBody().get("status"));
        assertNotNull(response.getBody().get("corebankReference"));
        assertNotNull(response.getBody().get("billerReference"));

        Transaction stored = transactionRepository.findByOrderId("IT-1000").orElseThrow();
        assertEquals(TransactionStatus.SUCCESS, stored.getStatus());
    }

    @Test
    void payment_insufficientBalance_failsAndIsStoredAsFailed() {
        ResponseEntity<Map> response = postPayment(token(), "IT-1002", 600000);

        assertEquals(201, response.getStatusCode().value());
        assertEquals("FAILED", response.getBody().get("status"));
        assertEquals("Insufficient balance", response.getBody().get("message"));
        assertNull(response.getBody().get("corebankReference"));

        Transaction stored = transactionRepository.findByOrderId("IT-1002").orElseThrow();

        assertEquals(TransactionStatus.FAILED, stored.getStatus());
        assertNull(stored.getCorebankReference());
    }

    @Test
    void payment_billerFailure_keepsCorebankReference() {
        ResponseEntity<Map> response = postPayment(token(), "IT-1003-FAIL", 250000);

        assertEquals("FAILED", response.getBody().get("status"));
        assertEquals("Biller rejected the payment", response.getBody().get("message"));
        assertNotNull(response.getBody().get("corebankReference"));

        Transaction stored = transactionRepository.findByOrderId("IT-1003-FAIL").orElseThrow();

        assertEquals(TransactionStatus.FAILED, stored.getStatus());
        assertNotNull(stored.getCorebankReference(), "corebank reference must survive a downstream biller failure");
        assertNull(stored.getBillerReference());
    }

    @Test
    void payment_duplicateOrderId_returnsSameTransactionId() {
        ResponseEntity<Map> first = postPayment(token(), "IT-1004", 250000);
        ResponseEntity<Map> second = postPayment(token(), "IT-1004", 250000);

        assertEquals("SUCCESS", first.getBody().get("status"));
        assertTrue(second.getStatusCode().is2xxSuccessful() || second.getStatusCode().value() == 409);

        assertEquals(first.getBody().get("transactionId"), second.getBody().get("transactionId"));
    }
}

