package com.example.highschool_management.exception;

import com.example.highschool_management.dto.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import java.util.Map;

import java.nio.file.AccessDeniedException;

@Slf4j
@ControllerAdvice
public class GlobalExceptionHander {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<?> fileQuaLon(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(413).body(Map.of(
                "code", "FILE_TOO_LARGE", "message", "File tải lên tối đa 5 MB"));
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ApiResponse> handleException(RuntimeException ex) {
        log.error(ex.getMessage(), ex);
        return ResponseEntity.badRequest()
                .body(
                        ApiResponse.builder()
                        .message(ErrorCode.UNCATEGORIZED_EXCEPTION.getMessage())
                        .code(ErrorCode.UNCATEGORIZED_EXCEPTION.getCode()).build());
    }

    @ExceptionHandler(AppException.class)
    public ResponseEntity<ApiResponse> handleAppException(AppException ex) {
        ErrorCode errorCode = ex.getErrorCode();
        return ResponseEntity.status(errorCode.getCode())
                .body(
                        ApiResponse.builder()
                        .message(errorCode.getMessage())
                        .code(errorCode.getCode()).build());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse> handleMethodArgumentNotValidException(MethodArgumentNotValidException ex) {
        String defaultMessage = ex.getBindingResult().getFieldError()!=null
                ? ex.getBindingResult().getFieldError().getDefaultMessage()
                :ErrorCode.INVALID_KEY.getMessage();
        return ResponseEntity.badRequest()
                .body(
                        ApiResponse.builder()
                        .message(defaultMessage)
                        .code(ErrorCode.INVALID_KEY.getCode())
                        .build());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse> handleAccessDeniedException(AccessDeniedException ex) {
        ErrorCode errorCode =ErrorCode.UNAUTHORIZED;
        return ResponseEntity.status(errorCode.getStatusCode())
                .body(ApiResponse.builder()
                        .message(errorCode.getMessage())
                        .code(errorCode.getCode())
                        .build());
    }
}