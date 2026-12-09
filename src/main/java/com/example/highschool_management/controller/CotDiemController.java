package com.example.highschool_management.controller;

import com.example.highschool_management.dto.ApiResponse;
import com.example.highschool_management.dto.response.CotDiemResponse;
import com.example.highschool_management.enums.LoaiCotDiem;
import com.example.highschool_management.service.DotNhapDiemService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/cot-diem")
@PreAuthorize("hasRole('ADMIN')")
@Validated
public class CotDiemController {
    private final DotNhapDiemService dotNhapDiemService;

    @GetMapping
    public ApiResponse<List<CotDiemResponse>> layDanhSachCotDiem(
            @RequestParam("ma_hoc_ky") @Positive Long maHocKy,
            @RequestParam("loai") LoaiCotDiem loai) {
        return ApiResponse.<List<CotDiemResponse>>builder()
                .result(dotNhapDiemService.layDanhSachCotDiem(maHocKy, loai)).build();
    }
}
