package com.example.highschool_management.controller;

import com.example.highschool_management.dto.ApiResponse;
import com.example.highschool_management.dto.request.CreateDotNhapDiemRequest;
import com.example.highschool_management.dto.request.KhoaDotNhapDiemRequest;
import com.example.highschool_management.dto.request.LocDotNhapDiemRequest;
import com.example.highschool_management.dto.request.UpdateDotNhapDiemRequest;
import com.example.highschool_management.dto.response.ChiTietDotNhapDiemResponse;
import com.example.highschool_management.dto.response.DanhSachDotNhapDiemResponse;
import com.example.highschool_management.dto.response.DotNhapDiemResponse;
import com.example.highschool_management.dto.response.KhoaDotNhapDiemResponse;
import com.example.highschool_management.dto.response.PhanTrangResponse;
import com.example.highschool_management.service.DotNhapDiemService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/dot-nhap-diem")
@PreAuthorize("hasRole('ADMIN')")
@Validated
public class DotNhapDiemController {
    private final DotNhapDiemService dotNhapDiemService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<DotNhapDiemResponse> taoDotNhapDiem(
            @Valid @RequestBody CreateDotNhapDiemRequest request) {
        return ApiResponse.<DotNhapDiemResponse>builder()
                .result(dotNhapDiemService.taoDotNhapDiem(request))
                .build();
    }

    @GetMapping
    public ApiResponse<PhanTrangResponse<DanhSachDotNhapDiemResponse>> layDanhSachDotNhapDiem(
            @Valid @ModelAttribute LocDotNhapDiemRequest request) {
        return ApiResponse.<PhanTrangResponse<DanhSachDotNhapDiemResponse>>builder()
                .result(dotNhapDiemService.layDanhSachDotNhapDiem(request))
                .build();
    }

    @GetMapping("/{id}")
    public ApiResponse<ChiTietDotNhapDiemResponse> layChiTietDotNhapDiem(@PathVariable Long id) {
        return ApiResponse.<ChiTietDotNhapDiemResponse>builder()
                .result(dotNhapDiemService.layChiTietDotNhapDiem(id))
                .build();
    }

    @PatchMapping("/{id}")
    public ApiResponse<DotNhapDiemResponse> capNhatDotNhapDiem(
            @PathVariable Long id, @Valid @RequestBody UpdateDotNhapDiemRequest request) {
        return ApiResponse.<DotNhapDiemResponse>builder()
                .result(dotNhapDiemService.capNhatDotNhapDiem(id, request))
                .build();
    }

    @PatchMapping("/{id}/khoa")
    public ApiResponse<KhoaDotNhapDiemResponse> khoaDotNhapDiem(
            @PathVariable Long id, @Valid @RequestBody KhoaDotNhapDiemRequest request) {
        return ApiResponse.<KhoaDotNhapDiemResponse>builder()
                .result(dotNhapDiemService.khoaDotNhapDiem(id, request))
                .build();
    }
}
