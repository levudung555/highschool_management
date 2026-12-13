package com.example.highschool_management.exception;

import com.example.highschool_management.controller.TiepNhanHocSinhController;
import com.example.highschool_management.controller.PhanLopController;
import com.example.highschool_management.controller.HoSoHocSinhController;
import com.example.highschool_management.controller.DiemDanhController;
import com.example.highschool_management.controller.KetChuyenController;
import com.example.highschool_management.controller.CongTruongController;
import com.example.highschool_management.controller.RenLuyenController;
import com.example.highschool_management.controller.BaoCaoController;
import com.example.highschool_management.controller.NhatKyController;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;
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
@RestControllerAdvice(assignableTypes = {TiepNhanHocSinhController.class, PhanLopController.class,
        HoSoHocSinhController.class, DiemDanhController.class, KetChuyenController.class,
        CongTruongController.class, RenLuyenController.class, BaoCaoController.class, NhatKyController.class})
public class TiepNhanHocSinhAdvice {
    public record Issue(String field, String message) {}
    public record Loi(String code, String message, List<?> issues) {}

    @ExceptionHandler(LoiKetChuyen.class)
    public ResponseEntity<Loi> loiKetChuyen(LoiKetChuyen ex) {
        return ResponseEntity.status(409).body(new Loi("ROLLOVER_CONFLICT", ex.getMessage(), ex.getIssues()));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Loi> thieuThamSo(MissingServletRequestParameterException ex) {
        return loiThamSo(ex.getParameterName(), "Thiếu tham số bắt buộc");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Loi> saiThamSo(MethodArgumentTypeMismatchException ex) {
        return loiThamSo(ex.getName(), "Tham số không đúng định dạng");
    }

    private ResponseEntity<Loi> loiThamSo(String field, String message) {
        return ResponseEntity.status(422).body(new Loi("INVALID_INPUT", message, List.of(new Issue(field, message))));
    }

    @ExceptionHandler(LoiPhanLop.class)
    public ResponseEntity<Loi> loiPhanLop(LoiPhanLop ex) {
        return ResponseEntity.status(422).body(new Loi("INVALID_PLACEMENT", ex.getMessage(), ex.getIssues()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Loi> saiKieu(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(new Loi("INVALID_BODY",
                "Kiểm tra kiểu dữ liệu và ngày theo định dạng yyyy-MM-dd", List.of()));
    }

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
                new Loi("FORBIDDEN", "Tài khoản không có quyền thực hiện chức năng này", List.of()));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Loi> loiDatabase(DataAccessException ex) {
        log.error("Lỗi truy cập dữ liệu học sinh", ex);
        return ResponseEntity.internalServerError().body(new Loi(
                "DATABASE_ERROR", "Lỗi dữ liệu. Kiểm tra các hồ sơ đã lưu trước khi thử lại.", List.of()));
    }
}
