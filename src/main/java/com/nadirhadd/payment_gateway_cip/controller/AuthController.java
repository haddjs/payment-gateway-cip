package com.nadirhadd.payment_gateway_cip.controller;

import com.nadirhadd.payment_gateway_cip.dto.request.TokenRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

@Tag(name = "Authentication")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final JwtEncoder jwtEncoder;
    private final String demoClientId;
    private final String demoClientSecret;
    private final long expirationMinutes;

    public AuthController(JwtEncoder jwtEncoder,
                          @Value("${security.demo-client.id}") String demoClientId,
                          @Value("${security.demo-client.secret}") String demoClientSecret,
                          @Value("${security.jwt.expiration-minutes}") long expirationMinutes) {
        this.jwtEncoder = jwtEncoder;
        this.demoClientId = demoClientId;
        this.demoClientSecret = demoClientSecret;
        this.expirationMinutes = expirationMinutes;
    }

    @Operation(summary = "Get a demo access token")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Get generated token"),
            @ApiResponse(responseCode = "401", description = "Wrong credentials"),
            @ApiResponse(responseCode = "400", description = "Empty field")
    })

    @PostMapping("/token")
    public Map<String, String> token(@Valid @RequestBody TokenRequest request) {
        boolean idMatches = MessageDigest.isEqual(
                demoClientId.getBytes(StandardCharsets.UTF_8),
                request.clientId().getBytes(StandardCharsets.UTF_8)
        );
        boolean secretMatches = MessageDigest.isEqual(
                demoClientSecret.getBytes(StandardCharsets.UTF_8),
                request.clientSecret().getBytes(StandardCharsets.UTF_8)
        );
        if (!idMatches || !secretMatches) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid client credentials");
        }

        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("payment-gateway-cip")
                .subject(request.clientId())
                .issuedAt(now)
                .expiresAt(now.plus(expirationMinutes, ChronoUnit.MINUTES))
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        return Map.of("access_token", token, "token_type", "Bearer");
    }
}
