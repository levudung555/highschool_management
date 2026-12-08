package com.example.highschool_management.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {

    UNCATEGORIZED_EXCEPTION(9999, "Uncategorized Exception", HttpStatus.INTERNAL_SERVER_ERROR),
    AUTHENTICATION_FAILED(1001,"Authentication failed", HttpStatus.UNAUTHORIZED),
    USER_NOT_EXISTED(1002, "User not existed", HttpStatus.NOT_FOUND),
    INVALID_KEY(1003,"Invalid input",HttpStatus.BAD_REQUEST),
    UNAUTHORIZED(1004,"You do not have permission",HttpStatus.FORBIDDEN);

    ErrorCode(int code, String message, HttpStatus statusCode){
        this.code = code;
        this.message = message;
        this.statusCode = statusCode;
    }

    private final int code;
    private final String message;
    private final HttpStatus statusCode;
}
