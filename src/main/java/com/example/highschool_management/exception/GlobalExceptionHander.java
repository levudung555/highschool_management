package com.example.highschool_management.exception;

import com.example.highschool_management.dto.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import java.util.Map;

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
}
