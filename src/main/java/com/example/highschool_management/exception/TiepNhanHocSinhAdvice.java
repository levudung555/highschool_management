package com.example.highschool_management.exception;

import com.example.highschool_management.controller.TiepNhanHocSinhController;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = TiepNhanHocSinhController.class)
public class TiepNhanHocSinhAdvice {
    public record Issue(String field, String message) {}
    public record Loi(String code, String message, List<Issue> issues) {}

    @ExceptionHandler(LoiNamHoc.class)
    public ResponseEntity<Loi> loiNghiepVu(LoiNamHoc ex) {
        return ResponseEntity.status(ex.getStatus()).body(new Loi(
                ex.getCode(), ex.getMessage(), List.of(new Issue(ex.getField(), ex.getMessage()))));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Loi> loiDuLieu(MethodArgumentNotValidException ex) {
        var issues = ex.getBindingResult().getFieldErrors().stream()
                .map(f -> new Issue(f.getField(), f.getDefaultMessage())).toList();
        return ResponseEntity.status(422).body(new Loi("INVALID_INPUT", "Dữ liệu chưa hợp lệ", issues));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Loi> thieuQuyen(AccessDeniedException ex) {
        return ResponseEntity.status(403).body(
                new Loi("FORBIDDEN", "Chỉ giáo vụ được tiếp nhận học sinh", List.of()));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Loi> loiDatabase(DataAccessException ex) {
        log.error("Lỗi truy cập dữ liệu UC03", ex);
        return ResponseEntity.internalServerError().body(new Loi(
                "DATABASE_ERROR", "Lỗi dữ liệu. Kiểm tra các hồ sơ đã lưu trước khi thử lại.", List.of()));
    }
}
