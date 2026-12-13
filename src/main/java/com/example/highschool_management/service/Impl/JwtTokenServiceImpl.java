package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.InvalidatedTokenDao;
import com.example.highschool_management.exception.AppException;
import com.example.highschool_management.exception.ErrorCode;
import com.example.highschool_management.model.InvalidToken;
import com.example.highschool_management.model.TaiKhoan;
import com.example.highschool_management.service.JwtTokenService;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.text.ParseException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
public class JwtTokenServiceImpl implements JwtTokenService {
    @Value("${jwt.signer-key}")
    @NonFinal
    protected String SIGNER_KEY;

    @Value("${jwt.issuer}")
    @NonFinal
    protected String ISSUER;

    @Value("${jwt.valid-duration}")
    @NonFinal
    protected Long VALID_DURATION;

    @Value("${jwt.refreshable-duration}")
    @NonFinal
    protected Long REFRESHABLE_DURATION;

    InvalidatedTokenDao invalidatedTokenDao;

    @Override
    public String generateToken(TaiKhoan tk, Long duration) {
        if (tk.getVaiTro() == null || tk.getVaiTro().isBlank()) {
            throw new IllegalArgumentException("Tài Khoản chưa được phân quyền");
        }
        JWSHeader header = new JWSHeader(JWSAlgorithm.HS512);
        JWTClaimsSet claims =
                new JWTClaimsSet.Builder()
                        .subject(tk.getTenDangNhap())
                        .issuer(ISSUER)
                        .issueTime(new Date())
                        .expirationTime(
                                new Date(
                                        Instant.now()
                                                .plus(duration, ChronoUnit.SECONDS)
                                                .toEpochMilli()))
                        .jwtID(UUID.randomUUID().toString())
                        .claim("scope", "ROLE_" + tk.getVaiTro())
                        .build();
        Payload payload = new Payload(claims.toJSONObject());
        JWSObject jwsObject = new JWSObject(header, payload);
        try {
            jwsObject.sign(new MACSigner(SIGNER_KEY.getBytes()));
            return jwsObject.serialize();
        } catch (Exception e) {
            log.error("Không thể kí JWT");
            throw new RuntimeException("Đã xảy ra lỗi khi ký JWT", e);
        }
    }

    @Override
    public SignedJWT verifierToken(String token, boolean isRefresh)
            throws JOSEException, ParseException {
        JWSVerifier verifier = new MACVerifier(SIGNER_KEY);
        SignedJWT signedJWT = SignedJWT.parse(token);
        if (!JWSAlgorithm.HS512.equals(signedJWT.getHeader().getAlgorithm())) {
            throw new AppException(ErrorCode.AUTHENTICATION_FAILED);
        }
        if (!ISSUER.equals(signedJWT.getJWTClaimsSet().getIssuer())) {
            throw new AppException(ErrorCode.AUTHENTICATION_FAILED);
        }
        var verifiedJWT = signedJWT.verify(verifier);
        Date expriTime =
                (isRefresh)
                        ? new Date(
                                signedJWT
                                        .getJWTClaimsSet()
                                        .getExpirationTime()
                                        .toInstant()
                                        .plus(REFRESHABLE_DURATION, ChronoUnit.SECONDS)
                                        .toEpochMilli())
                        : signedJWT.getJWTClaimsSet().getExpirationTime();
        if (!(verifiedJWT && expriTime.after(new Date()))) {
            throw new AppException(ErrorCode.AUTHENTICATION_FAILED);
        }
        if (invalidatedTokenDao.existsbyId(signedJWT.getJWTClaimsSet().getJWTID())) {
            throw new AppException(ErrorCode.AUTHENTICATION_FAILED);
        }

        return signedJWT;
    }

    @Override
    public void revokeToken(String token) throws JOSEException, ParseException {
        var signedJWT = verifierToken(token, false);
        String jti = signedJWT.getJWTClaimsSet().getJWTID();
        Date expirationTime = signedJWT.getJWTClaimsSet().getExpirationTime();

        InvalidToken invalidToken =
                InvalidToken.builder().id(jti).expire_time(expirationTime).build();
        invalidatedTokenDao.save(invalidToken);
    }
}
