package com.example.highschool_management.exception;

import lombok.Getter;
import org.springframework.http.HttpStatusCode;

@Getter
public class LoiNamHoc extends RuntimeException {
    private final HttpStatusCode status;
    private final String code;
    private final String field;

    public LoiNamHoc(int status, String code, String field, String message) {
        super(message);
        this.status = HttpStatusCode.valueOf(status);
        this.code = code;
        this.field = field;
    }
}
