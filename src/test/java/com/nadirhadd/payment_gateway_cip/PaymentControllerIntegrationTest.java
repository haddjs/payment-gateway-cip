package com.nadirhadd.payment_gateway_cip;

import com.nadirhadd.payment_gateway_cip.entity.Transaction;
import com.nadirhadd.payment_gateway_cip.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class PaymentControllerIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private TransactionRepository transactionRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
        transactionRepository.deleteAll();
    }

    @Test
    void createPayment_withoutAuth_returns401() throws Exception {
        String body = """
                {
                  "orderId": "ORD-UNAUTH-001",
                  "channel": "MOBILE_BANKING",
                  "amount": 50000.00,
                  "account": "1234567890",
                  "currency": "IDR",
                  "paymentMethod": "VA_BCA"
                }
                """;

        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createAndGetPayment_withBasicAuth_succeedsWithoutCsrfToken() throws Exception {
        String body = """
                {
                  "orderId": "ORD-AUTH-001",
                  "channel": "MOBILE_BANKING",
                  "amount": 50000.00,
                  "account": "1234567890",
                  "currency": "IDR",
                  "paymentMethod": "VA_BCA"
                }
                """;

        mockMvc.perform(post("/api/payments")
                        .with(httpBasic("dev", "12345"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transactionId").isNotEmpty())
                .andExpect(jsonPath("$.orderId").value("ORD-AUTH-001"))
                .andExpect(jsonPath("$.status").value("PENDING"));

        Transaction saved = transactionRepository.findByOrderId("ORD-AUTH-001").orElseThrow();
        assertThat(saved.getPaymentMethod()).isEqualTo("VA_BCA");

        mockMvc.perform(get("/api/payments/{id}", saved.getId())
                        .with(httpBasic("dev", "12345")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionId").value(saved.getId().toString()))
                .andExpect(jsonPath("$.orderId").value("ORD-AUTH-001"));
    }
}
