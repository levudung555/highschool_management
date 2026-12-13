package com.example.highschool_management.controller;

import com.example.highschool_management.dto.request.TiepNhanHocSinhRequest;
import com.example.highschool_management.dto.request.TiepNhanHangLoatRequest;
import com.example.highschool_management.dto.response.KetQuaTiepNhanHangLoat;
import com.example.highschool_management.service.TiepNhanHangLoatService;
import com.example.highschool_management.dto.response.HocSinhChuaPhanLopResponse;
import com.example.highschool_management.dto.response.HocSinhTraCuuResponse;
import com.example.highschool_management.dto.response.TiepNhanHocSinhResponse;
import com.example.highschool_management.service.TiepNhanHocSinhService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class TiepNhanHocSinhController {

    private final TiepNhanHocSinhService service;

    private final TiepNhanHangLoatService hangLoatService;

    @GetMapping("/nam-hoc/{maNamHoc}/hoc-sinh-nguon")
    public List<HocSinhTraCuuResponse> layDanhSachNguon(
            @PathVariable("maNamHoc") long maNamHoc,
            @RequestParam(name = "tuKhoa", defaultValue = "") String tuKhoa,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            Authentication authentication
    ) {
        return service.layDanhSachNguon(maNamHoc, tuKhoa, page, size, authentication.getName());
    }

    @PostMapping("/nam-hoc/{maNamHoc}/tiep-nhan/hang-loat")
    public KetQuaTiepNhanHangLoat tiepNhanHangLoat(
            @PathVariable("maNamHoc") long maNamHoc,
            @Valid @RequestBody TiepNhanHangLoatRequest request,
            Authentication authentication
    ) {
        return hangLoatService.tiepNhanHangLoat(maNamHoc, request, authentication.getName());
    }

    @GetMapping("/tiep-nhan/file-mau")
    public ResponseEntity<byte[]> taiFileMau(Authentication authentication) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=MauTiepNhanHocSinh.xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(hangLoatService.taiFileMau(authentication.getName()));
    }

    @PostMapping(value = "/nam-hoc/{maNamHoc}/tiep-nhan/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public KetQuaTiepNhanHangLoat importExcel(
            @PathVariable("maNamHoc") long maNamHoc,
            @RequestParam("file") MultipartFile file,
            Authentication authentication
    ) {
        return hangLoatService.importExcel(maNamHoc, file, authentication.getName());
    }

    @PostMapping("/nam-hoc/{maNamHoc}/tiep-nhan")
    public ResponseEntity<TiepNhanHocSinhResponse> tiepNhan(
            @PathVariable("maNamHoc") long maNamHoc,
            @Valid @RequestBody TiepNhanHocSinhRequest request,
            Authentication authentication
    ) {
        var ketQua = service.tiepNhan(
                maNamHoc, request, authentication.getName()
        );

        HttpStatus status = ketQua.moiTiepNhan()
                ? HttpStatus.CREATED
                : HttpStatus.OK;

        return ResponseEntity.status(status).body(ketQua);
    }

    @GetMapping("/nam-hoc/{maNamHoc}/hoc-sinh-chua-phan-lop")
    public List<HocSinhChuaPhanLopResponse> layDanhSachChuaPhanLop(
            @PathVariable("maNamHoc") long maNamHoc,
            Authentication authentication
    ) {
        return service.layDanhSachChuaPhanLop(
                maNamHoc, authentication.getName()
        );
    }
}
