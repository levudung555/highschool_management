package com.example.highschool_management.controller;

import com.example.highschool_management.dto.request.CapNhatDiemRequest;
import com.example.highschool_management.dto.request.PhanLopRequest;
import com.example.highschool_management.dto.response.HocSinhChuaPhanLopResponse;
import com.example.highschool_management.dto.response.PhanLopResponse;
import com.example.highschool_management.service.PhanLopService;
import com.example.highschool_management.service.TiepNhanHocSinhService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class PhanLopController {
    private final PhanLopService service;
    private final TiepNhanHocSinhService tiepNhan;

    @GetMapping(value = "/intakes", params = "unplaced=true")
    public List<HocSinhChuaPhanLopResponse> choPhanLop(@RequestParam("yearId") long yearId, Authentication auth) {
        return tiepNhan.layDanhSachChuaPhanLop(yearId, auth.getName());
    }

    @PutMapping("/intakes/{studentYearId}/score")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void capNhatDiem(@PathVariable("studentYearId") long id, @Valid @RequestBody CapNhatDiemRequest request,
                            Authentication auth) {
        service.capNhatDiem(id, request, auth.getName());
    }

    @PostMapping("/placements/preview")
    public PhanLopResponse xemTruoc(@Valid @RequestBody PhanLopRequest request, Authentication auth) {
        return service.xemTruoc(request, auth.getName());
    }

    @PostMapping("/placements")
    public PhanLopResponse.KetQua xacNhan(@Valid @RequestBody PhanLopRequest request,
            @RequestHeader(name = "Idempotency-Key", required = false) String key, Authentication auth) {
        return service.xacNhan(request, key, auth.getName());
    }

    @GetMapping("/classes/{classId}/roster")
    public List<PhanLopResponse.ThanhVien> danhSachLop(@PathVariable("classId") long classId,
            @RequestParam("asOf") LocalDate asOf, Authentication auth) {
        return service.danhSachLop(classId, asOf, auth.getName());
    }
}
