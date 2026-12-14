package com.example.highschool_management.controller;

import com.example.highschool_management.dto.request.DiemDanhRequest;
import com.example.highschool_management.dto.request.KhoaDiemDanhRequest;
import com.example.highschool_management.dto.request.TaoKeHoachDiemDanhRequest;
import com.example.highschool_management.dto.response.KhoaDiemDanhResponse;
import com.example.highschool_management.dto.response.PhieuDiemDanhResponse;
import com.example.highschool_management.service.DiemDanhService;
import com.example.highschool_management.service.KeHoachDiemDanhService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/attendance")
@RequiredArgsConstructor
public class DiemDanhController {
    private final DiemDanhService service;
    private final KeHoachDiemDanhService keHoachService;

    @PostMapping("/schedule")
    @PreAuthorize("hasRole('OFFICE')")
    public KeHoachDiemDanhService.KetQuaTao taoKeHoach(
            @Valid @RequestBody TaoKeHoachDiemDanhRequest request,
            Authentication auth) {
        return keHoachService.tao(request, auth.getName());
    }

    @GetMapping
    public PhieuDiemDanhResponse xem(@RequestParam long classId, @RequestParam LocalDate day,
                                    @RequestParam String shift, Authentication auth) {
        return service.xem(classId, day, shift, auth.getName());
    }

    @PutMapping
    public PhieuDiemDanhResponse luu(@Valid @RequestBody DiemDanhRequest request, Authentication auth) {
        return service.luu(request, auth.getName());
    }

    @GetMapping("/lock")
    public KhoaDiemDanhResponse xemKhoa(@RequestParam long classId, @RequestParam LocalDate day,
                                       @RequestParam String shift, Authentication auth) {
        return service.xemKhoa(classId, day, shift, auth.getName());
    }

    @PutMapping("/lock")
    public KhoaDiemDanhResponse capNhatKhoa(@Valid @RequestBody KhoaDiemDanhRequest request, Authentication auth) {
        return service.capNhatKhoa(request, auth.getName());
    }
}
