package com.nadirhadd.payment_gateway_cip.mock;

import com.nadirhadd.payment_gateway_cip.client.dto.BillerPayRequest;
import com.nadirhadd.payment_gateway_cip.client.dto.BillerPayResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Tag(name = "Simulated external systems")
@RestController
@RequestMapping("/api/biller")
public class MockBillerController {

    private static final Logger log = LoggerFactory.getLogger(MockBillerController.class);

    @Operation(summary = "Simulated biller payment")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "SUCCESS or FAILED, see status and message in the body"),
            @ApiResponse(responseCode = "500", description = "Simulated outage (orderId ending in ERROR)")
    })

    @PostMapping("/pay")
    public BillerPayResponse pay(@RequestBody BillerPayRequest request) {
        log.info("Mock biller pay: orderId={}, amount={}, method={}",
                request.orderId(), request.amount(), request.paymentMethod());
        if (request.orderId().endsWith("FAIL")) {
            return new BillerPayResponse(null, "FAILED", "Biller rejected the payment");
        }

        if (request.orderId().endsWith("ERROR")) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Biller unavailable");
        }

        return new BillerPayResponse("BILLER" + System.currentTimeMillis(), "SUCCESS", null);
    }
}
