package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.TaiKhoanDao;
import com.example.highschool_management.dto.request.AuthenticationRequest;
import com.example.highschool_management.dto.request.IntrospectRequest;
import com.example.highschool_management.dto.request.LogoutRequest;
import com.example.highschool_management.dto.request.RefreshRequest;
import com.example.highschool_management.dto.response.AuthenticationResponse;
import com.example.highschool_management.dto.response.IntrospectResponse;
import com.example.highschool_management.exception.AppException;
import com.example.highschool_management.exception.ErrorCode;
import com.example.highschool_management.model.TaiKhoan;
import com.example.highschool_management.service.AuthenticationService;
import com.example.highschool_management.service.JwtTokenService;
import com.nimbusds.jose.JOSEException;
import java.text.ParseException;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Slf4j
public class AuthenticationServiceImpl implements AuthenticationService {
    @NonFinal
    @Value("${jwt.valid-duration}")
    protected Long VALID_DURATION;

    @NonFinal
    @Value("${jwt.refreshable-duration}")
    protected Long REFRESHABLE_DURATION;

    TaiKhoanDao taiKhoanDao;
    PasswordEncoder passwordEncoder;
    JwtTokenService jwtTokenService;

    @Override
    public AuthenticationResponse authentication(AuthenticationRequest request) {
        TaiKhoan tk =
                taiKhoanDao
                        .findByTenDangNhap(request.tenDangNhap())
                        .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
        boolean match = passwordEncoder.matches(request.matKhau(), tk.getMatKhauDaBam());
        if (!match || !Boolean.TRUE.equals(tk.getDangHoatDong())) {
            throw new AppException(ErrorCode.AUTHENTICATION_FAILED);
        }
        var token = jwtTokenService.generateToken(tk, VALID_DURATION);
        return AuthenticationResponse.builder().token(token).authenticated(true).build();
    }

    @Override
    public AuthenticationResponse refreshToken(RefreshRequest request)
            throws ParseException, JOSEException {
        var signToken = jwtTokenService.verifierToken(request.token(), true);
        jwtTokenService.revokeToken(request.token());
        var tenDangNhap =
                taiKhoanDao
                        .findByTenDangNhap(signToken.getJWTClaimsSet().getSubject())
                        .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
        if (!Boolean.TRUE.equals(tenDangNhap.getDangHoatDong())) throw new AppException(ErrorCode.AUTHENTICATION_FAILED);
        var token = jwtTokenService.generateToken(tenDangNhap, REFRESHABLE_DURATION);
        return AuthenticationResponse.builder().token(token).authenticated(true).build();
    }

    @Override
    public IntrospectResponse introspect(IntrospectRequest request) {
        var token = request.token();
        boolean isValid = true;
        try {
            jwtTokenService.verifierToken(token, false);
        } catch (ParseException | JOSEException e) {
            isValid = false;
        }
        return IntrospectResponse.builder().valid(isValid).build();
    }

    @Override
    public void logout(LogoutRequest request) {
        try {
            jwtTokenService.revokeToken(request.token());
        } catch (AppException e) {
            log.error(e.getMessage());
        } catch (ParseException | JOSEException ex) {
            throw new AppException(ErrorCode.AUTHENTICATION_FAILED);
        }
    }
}
