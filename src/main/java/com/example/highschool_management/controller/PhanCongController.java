package com.example.highschool_management.controller;

import com.example.highschool_management.dto.request.PhanCongChuNhiemRequest;
import com.example.highschool_management.dto.request.PhanCongGiangDayRequest;
import com.example.highschool_management.dto.response.KetQuaPhanCong;
import com.example.highschool_management.dto.response.PhanCongResponse;
import com.example.highschool_management.service.PhanCongService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class PhanCongController {

    private final PhanCongService phanCongService;

    @GetMapping("/classes/{classId}/assignments")
    public PhanCongResponse layPhanCong(
            @PathVariable("classId") long classId,
            @RequestParam("termId") long termId) {

        return phanCongService.layPhanCong(
                classId,
                termId
        );
    }

    @PutMapping("/classes/{classId}/homeroom")
    public KetQuaPhanCong phanCongChuNhiem(
            @PathVariable("classId") long classId,
            @Valid @RequestBody PhanCongChuNhiemRequest request,
            Authentication authentication) {

        return phanCongService.phanCongChuNhiem(
                classId,
                request,
                authentication.getName()
        );
    }

    @PutMapping("/offerings/{offeringId}/teachers")
    public KetQuaPhanCong phanCongGiangDay(
            @PathVariable("offeringId") long offeringId,
            @Valid @RequestBody PhanCongGiangDayRequest request,
            Authentication authentication) {

        return phanCongService.phanCongGiangDay(
                offeringId,
                request,
                authentication.getName()
        );
    }
}