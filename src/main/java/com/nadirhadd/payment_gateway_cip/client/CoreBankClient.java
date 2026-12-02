package com.nadirhadd.payment_gateway_cip.client;

import com.nadirhadd.payment_gateway_cip.client.dto.DebitRequest;
import com.nadirhadd.payment_gateway_cip.client.dto.DebitResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "corebank", url = "${clients.corebank.url}")
public interface CoreBankClient {

    @PostMapping("/api/corebank/debit")
    DebitResponse debit(@RequestBody DebitRequest request);
}
