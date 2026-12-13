package com.example.highschool_management.exception;

import com.example.highschool_management.dto.ApiResponse;
import jakarta.validation.ConstraintViolationException;
import java.sql.SQLException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Slf4j
@ControllerAdvice
public class GlobalExceptionHander {

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ApiResponse> handleException(RuntimeException ex) {
        log.error("Lỗi xử lý yêu cầu", ex);
        return ResponseEntity.internalServerError()
                .body(
                        ApiResponse.builder()
                                .message(ErrorCode.UNCATEGORIZED_EXCEPTION.getMessage())
                                .code(ErrorCode.UNCATEGORIZED_EXCEPTION.getCode())
                                .build());
    }

    @ExceptionHandler(AppException.class)
    public ResponseEntity<ApiResponse> handleAppException(AppException ex) {
        ErrorCode errorCode = ex.getErrorCode();
        return ResponseEntity.status(errorCode.getStatusCode())
                .body(
                        ApiResponse.builder()
                                .message(errorCode.getMessage())
                                .code(errorCode.getCode())
                                .build());
    }

    @ExceptionHandler({
        HttpMessageNotReadableException.class,
        MethodArgumentTypeMismatchException.class,
        MissingServletRequestParameterException.class,
        MethodArgumentNotValidException.class,
        BindException.class,
        ConstraintViolationException.class
    })
    public ResponseEntity<ApiResponse> handleInvalidRequest(Exception ex) {
        ErrorCode errorCode = ErrorCode.INVALID_KEY;
        return ResponseEntity.status(errorCode.getStatusCode())
                .body(
                        ApiResponse.builder()
                                .code(errorCode.getCode())
                                .message(errorCode.getMessage())
                                .build());
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<ApiResponse> handleDuplicateKey(DuplicateKeyException ex) {
        ErrorCode errorCode = ErrorCode.DOT_NHAP_DIEM_TRUNG_TEN;
        return ResponseEntity.status(errorCode.getStatusCode())
                .body(
                        ApiResponse.builder()
                                .code(errorCode.getCode())
                                .message(errorCode.getMessage())
                                .build());
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ApiResponse> handleDataAccessException(DataAccessException ex) {
        if (ex instanceof PessimisticLockingFailureException
                || ex.getMostSpecificCause() instanceof SQLException sql
                        && (sql.getErrorCode() == 1205 || sql.getErrorCode() == 1213)) {
            return handleAppException(new AppException(ErrorCode.XUNG_DOT_GHI_DU_LIEU));
        }
        log.error("Lỗi truy cập dữ liệu", ex);
        return ResponseEntity.internalServerError()
                .body(
                        ApiResponse.builder()
                                .message(ErrorCode.UNCATEGORIZED_EXCEPTION.getMessage())
                                .code(ErrorCode.UNCATEGORIZED_EXCEPTION.getCode())
                                .build());
    }

    @ExceptionHandler({AccessDeniedException.class, java.nio.file.AccessDeniedException.class})
    public ResponseEntity<ApiResponse> handleAccessDeniedException(Exception ex) {
        ErrorCode errorCode = ErrorCode.UNAUTHORIZED;
        return ResponseEntity.status(errorCode.getStatusCode())
                .body(
                        ApiResponse.builder()
                                .message(errorCode.getMessage())
                                .code(errorCode.getCode())
                                .build());
    }
}
