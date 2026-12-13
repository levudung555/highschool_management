package com.example.highschool_management.configuration;

import com.example.highschool_management.dto.request.IntrospectRequest;
import com.example.highschool_management.service.AuthenticationService;
import com.example.highschool_management.dao.TaiKhoanDao;
import java.util.Objects;
import javax.crypto.spec.SecretKeySpec;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CustomJwtDecoder implements JwtDecoder {

    @Value("${jwt.signer-key}")
    private String signerKey;

    final AuthenticationService authenticationService;
    final TaiKhoanDao taiKhoanDao;
    NimbusJwtDecoder nimbusJwtDecoder = null;

    @Override
    public Jwt decode(String token) throws JwtException {
        try {
            var response =
                    authenticationService.introspect(
                            IntrospectRequest.builder().token(token).build());
            if (!response.valid()) throw new JwtException("Invalid token");
        } catch (Exception e) {
            throw new JwtException("Error decoding token");
        }
        if (Objects.isNull(nimbusJwtDecoder)) {
            SecretKeySpec secretKeySpec = new SecretKeySpec(signerKey.getBytes(), "HS512");
            nimbusJwtDecoder =
                    NimbusJwtDecoder.withSecretKey(secretKeySpec)
                            .macAlgorithm(MacAlgorithm.HS512)
                            .build();
        }
        Jwt jwt = nimbusJwtDecoder.decode(token);
        // Quyền trong token cũ hết hiệu lực khi tài khoản bị khóa hoặc đổi vai trò.
        taiKhoanDao.findByTenDangNhap(jwt.getSubject())
                .filter(tk -> Boolean.TRUE.equals(tk.getDangHoatDong()))
                .filter(tk -> ("ROLE_" + tk.getVaiTro()).equals(jwt.getClaimAsString("scope")))
                .orElseThrow(() -> new JwtException("Phiên đăng nhập không còn hiệu lực"));
        return jwt;
    }
}
