package com.example.highschool_management.controller;

import com.example.highschool_management.dto.request.TaoNamHocRequest;
import com.example.highschool_management.dto.response.KetQuaTao;
import com.example.highschool_management.dto.response.NamHocResponse;
import com.example.highschool_management.dto.response.TrangKetQua;
import com.example.highschool_management.exception.LoiNamHoc;
import com.example.highschool_management.service.NamHocService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import com.example.highschool_management.dto.request.TaoHocKyRequest;
import com.example.highschool_management.dto.response.HocKyResponse;
import com.example.highschool_management.service.HocKyService;
import java.util.List;
import com.example.highschool_management.dto.request.TaoLopHocRequest;
import com.example.highschool_management.dto.response.LopHocResponse;
import com.example.highschool_management.service.LopHocService;

@RestController
@RequestMapping("/api/v1/years")
public class NamHocController {

    private final NamHocService namHocService;
    private final HocKyService hocKyService;
    private final LopHocService lopHocService;

    public record SuaSiSoRequest(@Positive int siSoToiDa, @Positive int version) {}

    @PatchMapping("/{id}/classes/{classId}/capacity")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void suaSiSo(@PathVariable("id") int id, @PathVariable("classId") int classId,
                        @Valid @RequestBody SuaSiSoRequest request) {
        lopHocService.suaSiSo(id, classId, request.siSoToiDa(), request.version());
    }

    public NamHocController(NamHocService namHocService, HocKyService hocKyService, LopHocService lopHocService) {
        this.namHocService = namHocService;
        this.hocKyService = hocKyService;
        this.lopHocService = lopHocService;
    }

    @GetMapping
    public TrangKetQua<NamHocResponse> layDanhSach(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {
        return namHocService.layDanhSach(page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public KetQuaTao tao(@Valid @RequestBody TaoNamHocRequest request) {
        return namHocService.tao(request);
    }

    public record ChiTietLoi(String field, String message) {}

    public record PhanHoiLoi(
            String code,
            String message,
            List<ChiTietLoi> issues
    ) {}

    @ExceptionHandler(LoiNamHoc.class)
    public ResponseEntity<PhanHoiLoi> xuLyLoiNamHoc(LoiNamHoc ex) {
        var chiTiet = new ChiTietLoi(ex.getField(), ex.getMessage());
        var loi = new PhanHoiLoi(
                ex.getCode(), ex.getMessage(), List.of(chiTiet)
        );
        return ResponseEntity.status(ex.getStatus()).body(loi);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<PhanHoiLoi> xuLyDuLieuThieu(
            MethodArgumentNotValidException ex) {

        List<ChiTietLoi> chiTiet = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(loi -> new ChiTietLoi(loi.getField(), loi.getDefaultMessage()))
                .toList();

        var loi = new PhanHoiLoi(
                "INVALID_INPUT", "Dữ liệu năm học chưa hợp lệ", chiTiet
        );
        return ResponseEntity.status(422).body(loi);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<PhanHoiLoi> xuLyThieuQuyen(AccessDeniedException ex) {
        var loi = new PhanHoiLoi(
                "FORBIDDEN", "Bạn không có quyền thực hiện thao tác này", List.of()
        );
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(loi);
    }

    @GetMapping("/{id}/terms")
    public TrangKetQua<HocKyResponse> layHocKy(
            @PathVariable("id") int maNamHoc,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {
        return hocKyService.layTheoNam(maNamHoc, page, size);
    }

    @PostMapping("/{id}/terms")
    @ResponseStatus(HttpStatus.CREATED)
    public KetQuaTao taoHocKy(
            @PathVariable("id") int maNamHoc,
            @Valid @RequestBody TaoHocKyRequest request) {
        return hocKyService.tao(maNamHoc, request);
    }

    @GetMapping("/{id}/classes")
    public TrangKetQua<LopHocResponse> layDanhSachLop(
            @PathVariable("id") int maNamHoc,
            @RequestParam(name = "grade", required = false) Integer khoi,
            @RequestParam(name = "q", defaultValue = "") String tuKhoa,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {

        return lopHocService.layTheoNam(maNamHoc, khoi, tuKhoa, page, size);
    }

    @PostMapping("/{id}/classes")
    @ResponseStatus(HttpStatus.CREATED)
    public KetQuaTao taoLop(
            @PathVariable("id") int maNamHoc,
            @Valid @RequestBody TaoLopHocRequest request) {

        return lopHocService.tao(maNamHoc, request);
    }
}
