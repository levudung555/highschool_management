package com.example.highschool_management.controller;

import com.example.highschool_management.dto.request.HuyKetChuyenRequest;
import com.example.highschool_management.dto.request.KetChuyenRequest;
import com.example.highschool_management.dto.response.KetChuyenResponse;
import com.example.highschool_management.dto.response.KetChuyenResponse.*;
import com.example.highschool_management.service.KetChuyenService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/rollovers")
@RequiredArgsConstructor
public class KetChuyenController {
    private final KetChuyenService service;

    @GetMapping
    public List<HocSinh> danhSach(@RequestParam long sourceClassId, Authentication auth) {
        return service.danhSach(sourceClassId, auth.getName());
    }

    @PostMapping("/preview")
    public KetChuyenResponse xemTruoc(@Valid @RequestBody KetChuyenRequest request, Authentication auth) {
        return service.xemTruoc(request, auth.getName());
    }

    @PostMapping
    public KetQua xacNhan(@Valid @RequestBody KetChuyenRequest request,
                          @RequestHeader(value = "Idempotency-Key", required = false) String key,
                          Authentication auth) {
        return service.xacNhan(request, key, auth.getName());
    }

    @PostMapping("/{id}/cancel")
    public DaHuy huy(@PathVariable long id, @Valid @RequestBody HuyKetChuyenRequest request, Authentication auth) {
        return service.huy(id, request, auth.getName());
    }
}
