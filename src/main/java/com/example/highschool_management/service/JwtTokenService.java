package com.example.highschool_management.service;


import com.example.highschool_management.model.TaiKhoan;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jwt.SignedJWT;

import java.text.ParseException;

public interface JwtTokenService {


    String generateToken(TaiKhoan tk , Long duration) ;


    SignedJWT verifierToken(String token, boolean isRefresh) throws JOSEException, ParseException;


    void revokeToken(String token) throws JOSEException, ParseException;


}
