package com.example.highschool_management.controller;

import com.example.highschool_management.dto.ApiResponse;
import com.example.highschool_management.dto.request.*;
import com.example.highschool_management.dto.response.*;
import com.example.highschool_management.service.SoDiemService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/so-diem")
@Validated
public class SoDiemController {
    private final SoDiemService service;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','OFFICE','TEACHER')")
    public ApiResponse<SoDiemResponse> laySoDiem(@Valid @ModelAttribute LocSoDiemRequest request) {
        return ApiResponse.<SoDiemResponse>builder().result(service.laySoDiem(request)).build();
    }

    @PutMapping("/diem")
    @PreAuthorize("hasAnyRole('OFFICE','TEACHER')")
    public ApiResponse<LuuDiemResponse> luuDiem(@Valid @RequestBody LuuDiemRequest request) {
        return ApiResponse.<LuuDiemResponse>builder().result(service.luuDiem(request)).build();
    }

    @GetMapping("/phan-cong")
    @PreAuthorize("hasAnyRole('OFFICE','TEACHER')")
    public ApiResponse<List<PhanCongNhapDiemResponse>> layPhanCongNhapDiem(
            @Valid @ModelAttribute LocPhanCongNhapDiemRequest request) {
        return ApiResponse.<List<PhanCongNhapDiemResponse>>builder()
                .result(service.layPhanCongNhapDiem(request))
                .build();
    }

    @GetMapping("/dot-nhap-diem")
    @PreAuthorize("hasAnyRole('OFFICE','TEACHER')")
    public ApiResponse<List<DotNhapDiemPhuHopResponse>> layDotNhapDiemPhuHop(
            @Valid @ModelAttribute LocDotNhapDiemPhuHopRequest request) {
        return ApiResponse.<List<DotNhapDiemPhuHopResponse>>builder()
                .result(service.layDotNhapDiemPhuHop(request))
                .build();
    }
}
