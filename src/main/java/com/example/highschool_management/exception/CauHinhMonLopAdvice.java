package com.example.highschool_management.exception;

import com.example.highschool_management.controller.CauHinhMonLopController;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = CauHinhMonLopController.class)
public class CauHinhMonLopAdvice {

    public record Issue(String field, String message) {}

    public record Loi(String code, String message, List<Issue> issues) {}

    @ExceptionHandler(LoiNamHoc.class)
    public ResponseEntity<Loi> loiNghiepVu(LoiNamHoc ex) {
        var issue = new Issue(ex.getField(), ex.getMessage());
        var body = new Loi(ex.getCode(), ex.getMessage(), List.of(issue));

        return ResponseEntity.status(ex.getStatus()).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Loi> loiDuLieu(MethodArgumentNotValidException ex) {
        var issues = ex.getBindingResult().getFieldErrors().stream()
                .map(f -> new Issue(f.getField(), f.getDefaultMessage()))
                .toList();

        return ResponseEntity.status(422).body(
                new Loi("INVALID_INPUT", "Dữ liệu cấu hình chưa hợp lệ", issues)
        );
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Loi> thieuQuyen(AccessDeniedException ex) {
        return ResponseEntity.status(403).body(
                new Loi("FORBIDDEN", "Chỉ quản trị trường được cấu hình", List.of())
        );
    }
}