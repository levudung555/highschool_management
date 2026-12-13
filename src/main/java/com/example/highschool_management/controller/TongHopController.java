package com.example.highschool_management.controller;

import com.example.highschool_management.dto.ApiResponse;
import com.example.highschool_management.dto.request.ChotTongHopRequest;
import com.example.highschool_management.dto.request.XemTruocTongHopRequest;
import com.example.highschool_management.dto.response.TongHopResponses;
import com.example.highschool_management.service.TongHopService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/tong-hop")
@RequiredArgsConstructor
@PreAuthorize("hasRole('OFFICE')")
public class TongHopController {
    private final TongHopService tongHopService;

    @PostMapping("/xem-truoc")
    public ApiResponse<TongHopResponses.XemTruoc> xemTruoc(
            @Valid @RequestBody XemTruocTongHopRequest request) {
        return ApiResponse.<TongHopResponses.XemTruoc>builder()
                .result(tongHopService.xemTruoc(request))
                .build();
    }

    @PostMapping("/chot")
    public ApiResponse<TongHopResponses.Chot> chot(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody ChotTongHopRequest request) {
        return ApiResponse.<TongHopResponses.Chot>builder()
                .result(tongHopService.chot(request, idempotencyKey))
                .build();
    }
}
