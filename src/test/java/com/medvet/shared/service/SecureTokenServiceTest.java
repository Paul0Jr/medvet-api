package com.medvet.shared.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class SecureTokenServiceTest {

    private static final String VALID_SECRET = "test-only-secret-with-at-least-32-bytes";

    @Test
    void shouldRejectBlankSecret() {
        assertThrows(IllegalStateException.class, () -> new SecureTokenService(" "));
    }

    @Test
    void shouldRejectShortSecret() {
        assertThrows(IllegalStateException.class, () -> new SecureTokenService("short-secret"));
    }

    @Test
    void shouldGenerateAndParseTokenWithValidSecret() {
        SecureTokenService service = new SecureTokenService(VALID_SECRET);
        SecureTokenService.TokenPayload payload = new SecureTokenService.TokenPayload(
                "student@example.com",
                "Student",
                null,
                Instant.now().plusSeconds(60).getEpochSecond());

        SecureTokenService.TokenPayload parsed = service.parseToken(service.generateToken(payload));

        assertEquals(payload, parsed);
        assertFalse(parsed.isExpired());
    }
}
