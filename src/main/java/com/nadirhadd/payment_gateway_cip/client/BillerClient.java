package com.nadirhadd.payment_gateway_cip.client;

import com.nadirhadd.payment_gateway_cip.client.dto.BillerPayRequest;
import com.nadirhadd.payment_gateway_cip.client.dto.BillerPayResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "corebank", url = "${clients.corebank.url}")
public interface BillerClient {

    @PostMapping("/api/biller/pay")
    BillerPayResponse pay(@RequestBody BillerPayRequest request);
}
