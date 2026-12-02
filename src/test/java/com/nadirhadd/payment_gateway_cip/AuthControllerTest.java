package com.nadirhadd.payment_gateway_cip;

import com.nadirhadd.payment_gateway_cip.controller.AuthController;
import com.nadirhadd.payment_gateway_cip.dto.request.TokenRequest;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Map;

class AuthControllerTest {
    private static final String JWT_SECRET = "JsczTvQBr3ghhSF1fgSRLSxHJAuuheMqt1qr7/HXnXA=";
    private AuthController controller;

    private ResponseStatusException assertRejected(String clientId, String secret) {
        return assertThrows(ResponseStatusException.class,
                () -> controller.token(new TokenRequest(clientId, secret)));
    }

    @BeforeEach
    void setUp() {
        SecretKey key = new SecretKeySpec(JWT_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        controller = new AuthController(encoder, "client-1", "client-secret", 60);
    }

    @Test
    void token_validCredentials_returnsBearerToken() {
        Map<String, String> result = controller.token(new TokenRequest("client-1", "client-secret"));

        assertEquals("Bearer", result.get("token_type"));
        assertFalse(result.get("access_token").isBlank());
    }

    @Test
    void token_wrongSecret_throwsUnauthorized() {
        ResponseStatusException ex = assertRejected("client-1", "wrong-secret");

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        assertNull(ex.getCause());
    }

    @Test
    void token_wrongClientId_throwsUnauthorized() {
        ResponseStatusException ex = assertRejected("wrong-client", "client-secret");

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        assertNull(ex.getCause());
    }
}
