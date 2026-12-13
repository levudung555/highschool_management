package com.example.highschool_management.controller;

import com.example.highschool_management.dto.ApiResponse;
import com.example.highschool_management.dto.request.TaoDanhGiaLaiRequest;
import com.example.highschool_management.dto.response.TongHopResponses;
import com.example.highschool_management.service.TongHopService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/danh-gia-lai")
@RequiredArgsConstructor
@PreAuthorize("hasRole('OFFICE')")
public class DanhGiaLaiController {
    private final TongHopService tongHopService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<TongHopResponses.DanhGiaLai> tao(
            @Valid @RequestBody TaoDanhGiaLaiRequest request) {
        return ApiResponse.<TongHopResponses.DanhGiaLai>builder()
                .result(tongHopService.taoDanhGiaLai(request))
                .build();
    }
}
