package com.nadirhadd.payment_gateway_cip;

import com.nadirhadd.payment_gateway_cip.controller.PaymentController;
import com.nadirhadd.payment_gateway_cip.dto.response.PaymentResponse;
import com.nadirhadd.payment_gateway_cip.enums.TransactionStatus;
import com.nadirhadd.payment_gateway_cip.exceptions.GlobalExceptionHandler;
import com.nadirhadd.payment_gateway_cip.exceptions.TransactionNotFoundException;
import com.nadirhadd.payment_gateway_cip.service.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;

@ExtendWith(MockitoExtension.class)
class PaymentControllerTest {

    @Mock PaymentService paymentService;
    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new PaymentController(paymentService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void create_validRequest_returns201() throws Exception {
        UUID id = UUID.randomUUID();
        PaymentResponse response = new PaymentResponse("TX" + id, "INV-1",
                TransactionStatus.PENDING, null, null, null);
        when(paymentService.createPayment(any())).thenReturn(response);

        mockMvc.perform(post("/api/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"orderId":"INV-1", "channel":"MOBILE_BANKING", "amount":250000,
                        "account":"1234567890", "paymentMethod":"VIRTUAL_ACCOUNT"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value("INV-1"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void createPayment_negativeAmount_returns400() throws Exception {
        mockMvc.perform(post("/api/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"orderId":"INV-1", "channel":"MOBILE_BANKING", "amount":-5,
                        "account":"1234567890", "paymentMethod":"VIRTUAL_ACCOUNT"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.amount").exists());
        verifyNoInteractions(paymentService);
    }

    @Test
    void createPayment_malformedJson_returns400() throws Exception {
        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ this is not json }"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(paymentService);
    }

    @Test
    void createPayment_missingId_returns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(paymentService.getPayment(id)).thenThrow(new TransactionNotFoundException(id));

        mockMvc.perform(get("/api/payments/{id}", id))
                .andExpect(status().isNotFound());

        verify(paymentService).getPayment(id);
    }

    @Test
    void createPayment_existingId_returns200() throws Exception {
        UUID id = UUID.randomUUID();
        PaymentResponse response = new PaymentResponse("TX" + id, "INV-1", TransactionStatus.PENDING, null, null, null);
        when(paymentService.getPayment(id)).thenReturn(response);

        mockMvc.perform(get("/api/payments/{id}", "TX" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionId").value("TX" + id))
                .andExpect(jsonPath("$.orderId").value("INV-1"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void createPayment_unexpectedRuntimeException_returns500() throws Exception {
        when(paymentService.createPayment(any()))
                .thenThrow(new IllegalStateException("Server error"));

        mockMvc.perform(post("/api/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"orderId":"INV-1", "channel":"MOBILE_BANKING", "amount":250000,
                        "account":"1234567890", "paymentMethod":"VIRTUAL_ACCOUNT"}
                        """))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(not(containsString("Server error"))));
    }
}
