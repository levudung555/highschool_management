package com.example.highschool_management.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class PreviewTokenSigner {
    private final ObjectMapper mapper;
    private final byte[] key;

    public PreviewTokenSigner(ObjectMapper mapper, @Value("${jwt.signer-key}") String key) {
        this.mapper = mapper;
        this.key = key.getBytes(StandardCharsets.UTF_8);
    }

    public String tao(long maLop, String stage, Object source) {
        try {
            String body =
                    maLop
                            + "|"
                            + stage
                            + "|UC09-FORMULA-1.0|"
                            + sha256(mapper.writeValueAsBytes(source));
            String encoded =
                    Base64.getUrlEncoder()
                            .withoutPadding()
                            .encodeToString(body.getBytes(StandardCharsets.UTF_8));
            return encoded
                    + "."
                    + Base64.getUrlEncoder().withoutPadding().encodeToString(hmac(encoded));
        } catch (Exception e) {
            throw new IllegalStateException("Không thể tạo previewToken", e);
        }
    }

    public boolean hopLe(String token, long maLop, String stage, Object source) {
        String expected = tao(maLop, stage, source);
        return token != null
                && MessageDigest.isEqual(
                        expected.getBytes(StandardCharsets.UTF_8),
                        token.getBytes(StandardCharsets.UTF_8));
    }

    public boolean dungChuKyVaPhamVi(String token, long maLop, String stage) {
        try {
            String[] parts = token == null ? new String[0] : token.split("\\.", -1);
            if (parts.length != 2
                    || !MessageDigest.isEqual(
                            hmac(parts[0]), Base64.getUrlDecoder().decode(parts[1]))) return false;
            String payload =
                    new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
            return payload.startsWith(maLop + "|" + stage + "|UC09-FORMULA-1.0|");
        } catch (Exception e) {
            return false;
        }
    }

    private byte[] hmac(String value) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
    }

    private String sha256(byte[] bytes) throws Exception {
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
