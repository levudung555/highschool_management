package com.example.highschool_management.controller;

import com.example.highschool_management.service.RenLuyenService;
import com.example.highschool_management.service.RenLuyenService.*;
import com.example.highschool_management.utils.RenLuyenExcel;
import jakarta.validation.Valid;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/conduct")
public class RenLuyenController {
    private final RenLuyenService service;

    @GetMapping
    public Phieu xem(@RequestParam long classId, @RequestParam long termId, Authentication auth) {
        return service.xem(classId, termId, auth.getName());
    }

    @GetMapping("/report.xlsx")
    public ResponseEntity<byte[]> xuat(@RequestParam long classId, @RequestParam long termId,
                                       Authentication auth) throws IOException {
        Phieu phieu = service.xem(classId, termId, auth.getName());
        Ky ky = phieu.hocKy();
        String ten = "RenLuyen-" + ky.tenLop() + "-HK" + ky.thuTu() + "-" + ky.namHoc() + ".xlsx";
        var tep = ContentDisposition.attachment().filename(ten, StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, tep.toString())
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(RenLuyenExcel.xuat(phieu));
    }

    @PatchMapping
    public Phieu luu(@Valid @RequestBody YeuCau req, Authentication auth) {
        return service.luu(req, auth.getName());
    }
}
