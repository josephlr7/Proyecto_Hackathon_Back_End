package com.alertanorte.backend.service;

import com.alertanorte.backend.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Map;

@Service
public class AdminAuthService {

    private final String adminPin;
    private final String hmacSecret;

    public AdminAuthService(
        @Value("${app.admin.pin:2026}") String adminPin,
        @Value("${app.admin.secret:alerta-norte-coer-trujillo-2026}") String hmacSecret
    ) {
        this.adminPin = adminPin;
        this.hmacSecret = hmacSecret;
    }

    public Map<String, Object> login(String rawPin) {
        if (rawPin == null || !MessageDigest.isEqual(
            rawPin.trim().getBytes(StandardCharsets.UTF_8),
            adminPin.getBytes(StandardCharsets.UTF_8)
        )) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "PIN institucional incorrecto");
        }

        String issuedAt = String.valueOf(System.currentTimeMillis());
        String payload = "COER-TRUJILLO." + issuedAt;
        String token = payload + "." + sign(payload);

        return Map.of(
            "token", token,
            "role", "VERIFICADOR_OFICIAL",
            "label", "COER / Defensa Civil Trujillo"
        );
    }

    public boolean isValidAdminToken(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        String[] parts = token.trim().split("\\.");
        if (parts.length != 3 || !"COER-TRUJILLO".equals(parts[0])) {
            return false;
        }
        String payload = parts[0] + "." + parts[1];
        String expectedSig = sign(payload);
        return MessageDigest.isEqual(
            expectedSig.getBytes(StandardCharsets.UTF_8),
            parts[2].getBytes(StandardCharsets.UTF_8)
        );
    }

    public void requireAdmin(String token) {
        if (!isValidAdminToken(token)) {
            throw new ApiException(
                HttpStatus.UNAUTHORIZED,
                "Se requiere perfil Autoridad / COER para esta acción (ingresa en Modo Autoridad)."
            );
        }
    }

    private String sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(hmacSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo firmar el token de autoridad", ex);
        }
    }
}
