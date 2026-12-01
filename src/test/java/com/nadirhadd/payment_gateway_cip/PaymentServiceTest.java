package com.nadirhadd.payment_gateway_cip;

import com.nadirhadd.payment_gateway_cip.client.BillerClient;
import com.nadirhadd.payment_gateway_cip.client.CoreBankClient;
import com.nadirhadd.payment_gateway_cip.client.dto.BillerPayResponse;
import com.nadirhadd.payment_gateway_cip.client.dto.DebitResponse;
import com.nadirhadd.payment_gateway_cip.dto.request.PaymentRequest;
import com.nadirhadd.payment_gateway_cip.dto.response.PaymentResponse;
import com.nadirhadd.payment_gateway_cip.entity.Transaction;
import com.nadirhadd.payment_gateway_cip.enums.PaymentChannel;
import com.nadirhadd.payment_gateway_cip.enums.TransactionStatus;
import com.nadirhadd.payment_gateway_cip.repository.TransactionRepository;
import com.nadirhadd.payment_gateway_cip.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock TransactionRepository transactionRepository;
    @Mock CoreBankClient coreBankClient;
    @Mock BillerClient billerClient;
    @InjectMocks PaymentService paymentService;

    private PaymentRequest request(String orderId, BigDecimal amount) {
        return new PaymentRequest(orderId, PaymentChannel.MOBILE_BANKING, amount,
                "1234567890", null, "VIRTUAL_ACCOUNT");
    }

    @Test
    void createPayment_success() {
        when(transactionRepository.findByOrderId("INV-1")).thenReturn(Optional.empty());
        when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(coreBankClient.debit(any())).thenReturn(new DebitResponse("CB1", "SUCCESS", null));
        when(billerClient.pay(any())).thenReturn(new BillerPayResponse("BILLER1", "SUCCESS", null));

        PaymentResponse response = paymentService.createPayment(request("INV-1", new BigDecimal("250000")));

        assertEquals(TransactionStatus.SUCCESS, response.status());
        assertEquals("CB1", response.corebankReference());
        assertEquals("BILLER1", response.billerReference());
        assertNull(response.message());
    }

    @Test
    void createPayment_insufficientBalance() {
        when(transactionRepository.findByOrderId("INV-2")).thenReturn(Optional.empty());
        when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(coreBankClient.debit(any())).thenReturn(new DebitResponse("CB2", "FAILED", "Insufficient balance"));

        PaymentResponse response = paymentService.createPayment(request("INV-2", new BigDecimal("600000")));

        assertEquals(TransactionStatus.FAILED, response.status());
        assertEquals("Insufficient balance", response.message());
        assertNull(response.corebankReference());
        verify(billerClient, never()).pay(any());
    }

    @Test
    void createPayment_billerRejects() {
        when(transactionRepository.findByOrderId("INV-3")).thenReturn(Optional.empty());
        when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(coreBankClient.debit(any())).thenReturn(new DebitResponse("CB3", "SUCCESS", null));
        when(billerClient.pay(any())).thenReturn(new BillerPayResponse("BILLER3", "FAILED", "Biller rejected the payment"));

        PaymentResponse response = paymentService.createPayment(request("INV-3", new BigDecimal("250000")));

        assertEquals(TransactionStatus.FAILED, response.status());
        assertEquals("CB3", response.corebankReference());
        assertEquals("Biller rejected the payment", response.message());
        assertNull(response.billerReference());
    }
}
