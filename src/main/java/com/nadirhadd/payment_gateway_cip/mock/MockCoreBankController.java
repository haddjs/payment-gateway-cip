package com.nadirhadd.payment_gateway_cip.mock;

import com.nadirhadd.payment_gateway_cip.client.dto.DebitRequest;
import com.nadirhadd.payment_gateway_cip.client.dto.DebitResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@Tag(name = "Simulated external systems")
@RestController
@RequestMapping("/api/corebank")
public class MockCoreBankController {

    private static final Logger log = LoggerFactory.getLogger(MockCoreBankController.class);
    private static final BigDecimal BALANCE_LIMIT = new BigDecimal("500000");

    @Operation(summary = "Simulated core bank debit")
    @SecurityRequirements
    @ApiResponses(
            @ApiResponse(responseCode = "200", description = "SUCCESS or FAILED, see status and message in the body")
    )

    @PostMapping("/debit")
    public DebitResponse debit(@RequestBody DebitRequest request) {
        log.info("Mock corebank debit: account={}, amount={}", request.account(), request.amount());

        if (request.amount() == null || request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            return new DebitResponse(null, "FAILED", "Invalid amount");
        }
        if (request.amount().compareTo(BALANCE_LIMIT) > 0) {
            return new DebitResponse(null, "FAILED", "Insufficient balance");
        }

        return new DebitResponse("CB" + System.currentTimeMillis(), "SUCCESS", null);
    }
}
