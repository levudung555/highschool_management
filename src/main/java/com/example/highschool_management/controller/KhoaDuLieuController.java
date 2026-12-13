package com.example.highschool_management.controller;

import com.example.highschool_management.dto.ApiResponse;
import com.example.highschool_management.dto.request.KhoaCotDiemRequest;
import com.example.highschool_management.dto.request.KhoaRenLuyenRequest;
import com.example.highschool_management.dto.request.LocKhoaDuLieuRequest;
import com.example.highschool_management.dto.response.CapNhatKhoaCotDiemResponse;
import com.example.highschool_management.dto.response.KhoaDuLieuResponse;
import com.example.highschool_management.dto.response.KhoaRenLuyenResponse;
import com.example.highschool_management.service.KhoaDuLieuService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/khoa-du-lieu")
@PreAuthorize("hasRole('ADMIN')")
@Validated
public class KhoaDuLieuController {
    private final KhoaDuLieuService service;

    @GetMapping
    public ApiResponse<KhoaDuLieuResponse> layCauHinh(
            @Valid @ModelAttribute LocKhoaDuLieuRequest request) {
        return ApiResponse.<KhoaDuLieuResponse>builder()
                .result(service.layCauHinh(request.getMaLop(), request.getMaHocKy()))
                .build();
    }

    @PutMapping("/cot-diem")
    public ApiResponse<CapNhatKhoaCotDiemResponse> capNhatKhoaCotDiem(
            @Valid @RequestBody KhoaCotDiemRequest request) {
        return ApiResponse.<CapNhatKhoaCotDiemResponse>builder()
                .result(service.capNhatKhoaCotDiem(request))
                .build();
    }

    @PutMapping("/ren-luyen")
    public ApiResponse<KhoaRenLuyenResponse> capNhatKhoaRenLuyen(
            @Valid @RequestBody KhoaRenLuyenRequest request) {
        return ApiResponse.<KhoaRenLuyenResponse>builder()
                .result(service.capNhatKhoaRenLuyen(request))
                .build();
    }
}
