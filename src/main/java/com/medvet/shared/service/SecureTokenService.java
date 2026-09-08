package com.medvet.shared.service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class SecureTokenService {

    private final SecretKeySpec secretKey;
    private final ObjectMapper objectMapper = new ObjectMapper()
            .configure(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public SecureTokenService(@Value("${JWT_SECRET}") String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET deve ser configurado");
        }

        byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET deve possuir pelo menos 32 bytes");
        }

        byte[] keyBytes = new byte[16];
        System.arraycopy(secretBytes, 0, keyBytes, 0, keyBytes.length);
        this.secretKey = new SecretKeySpec(keyBytes, "AES");
    }

    public String generateToken(TokenPayload payload) {
        try {
            String json = objectMapper.writeValueAsString(payload);
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            byte[] encrypted = cipher.doFinal(json.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(encrypted);
        } catch (Exception e) {
            throw new RuntimeException("Erro ao gerar token de verificação", e);
        }
    }

    public TokenPayload parseToken(String tokenStr) {
        try {
            byte[] decoded = Base64.getUrlDecoder().decode(tokenStr);
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.DECRYPT_MODE, secretKey);
            byte[] decrypted = cipher.doFinal(decoded);
            String json = new String(decrypted, StandardCharsets.UTF_8);
            return objectMapper.readValue(json, TokenPayload.class);
        } catch (Exception e) {
            return null; // Token inválido ou corrompido
        }
    }

    public static record TokenPayload(
        String email,
        String name,
        String password,
        long expiryEpochSecond
    ) {
        @com.fasterxml.jackson.annotation.JsonIgnore
        public boolean isExpired() {
            return java.time.Instant.now().getEpochSecond() > expiryEpochSecond;
        }
    }
}
