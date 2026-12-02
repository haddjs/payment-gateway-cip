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
import com.nadirhadd.payment_gateway_cip.exceptions.TransactionNotFoundException;
import com.nadirhadd.payment_gateway_cip.repository.TransactionRepository;
import com.nadirhadd.payment_gateway_cip.service.PaymentService;
import feign.FeignException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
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

    private FeignException feignError() {
        Request feignRequest = Request.create(Request.HttpMethod.POST, "http://localhost/test",
                Map.of(), null, StandardCharsets.UTF_8, null);
        Response feignResponse = Response.builder()
                .status(500).reason("Server Error")
                .request(feignRequest).headers(Map.of()).build();
        return FeignException.errorStatus("test", feignResponse);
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
        when(coreBankClient.debit(any())).thenReturn(new DebitResponse(null, "FAILED", "Insufficient balance"));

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

    @Test
    void createPayment_coreBankUnavailable() {
        when(transactionRepository.findByOrderId("INV-6")).thenReturn(Optional.empty());
        when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(coreBankClient.debit(any())).thenThrow(feignError());

        PaymentResponse response = paymentService.createPayment(request("INV-6", new BigDecimal("250000")));

        assertEquals(TransactionStatus.FAILED, response.status());
        assertEquals("Core banking unavailable", response.message());
        verifyNoInteractions(billerClient);
    }

    @Test
    void createPayment_billerUnavailable() {
        when(transactionRepository.findByOrderId("INV-7")).thenReturn(Optional.empty());
        when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(coreBankClient.debit(any())).thenReturn(new DebitResponse("CB7", "SUCCESS", null));
        when(billerClient.pay(any())).thenThrow(feignError());

        PaymentResponse response = paymentService.createPayment(request("INV-7", new BigDecimal("250000")));

        assertEquals(TransactionStatus.FAILED, response.status());
        assertEquals("CB7", response.corebankReference());
        assertEquals("Biller unavailable", response.message());
    }

    @Test
    void createPayment_duplicateOrderId() {
        Transaction transaction = new Transaction("INV-4", PaymentChannel.MOBILE_BANKING, new BigDecimal("250000"), "1234567890", "IDR", "VIRTUAL_ACCOUNT");
        transaction.setStatus(TransactionStatus.SUCCESS);
        transaction.setBillerReference("BILLER4");
        when(transactionRepository.findByOrderId("INV-4")).thenReturn(Optional.of(transaction));

        PaymentResponse response = paymentService.createPayment(request("INV-4", new BigDecimal("250000")));

        assertEquals(TransactionStatus.SUCCESS, response.status());
        assertEquals("BILLER4", response.billerReference());
        verifyNoInteractions(coreBankClient, billerClient);
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void getPayment_found() {
        UUID id = UUID.randomUUID();
        Transaction transaction = new Transaction("INV-5", PaymentChannel.MOBILE_BANKING, new BigDecimal("250000"), "1234567890", "IDR", "VIRTUAL_ACCOUNT");
        when(transactionRepository.findById(id)).thenReturn(Optional.of(transaction));

        PaymentResponse response = paymentService.getPayment(id);

        assertEquals("INV-5", response.orderId());
        assertEquals(TransactionStatus.PENDING, response.status());
    }

    @Test
    void getPayment_notFound() {
        UUID id = UUID.randomUUID();
        when(transactionRepository.findById(id)).thenReturn(Optional.empty());
        assertThrows(TransactionNotFoundException.class, () -> paymentService.getPayment(id));
    }


}
