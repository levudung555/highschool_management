package com.example.highschool_management.exception;

import com.example.highschool_management.dto.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@Slf4j
@ControllerAdvice
public class GlobalExceptionHander {

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ApiResponse> handleException(RuntimeException ex) {
        log.error(ex.getMessage(), ex);
        return ResponseEntity.badRequest()
                .body(
                        ApiResponse.builder()
                        .message(ErrorCode.UNCATEGORIZED_EXCEPTION.getMessage())
                        .code(ErrorCode.UNCATEGORIZED_EXCEPTION.getCode()).build());
    }
}
