package com.example.highschool_management.controller;

import com.example.highschool_management.dao.HoSoHocSinhDao.BoLoc;
import com.example.highschool_management.dto.request.*;
import com.example.highschool_management.dto.response.HoSoHocSinhResponse;
import com.example.highschool_management.dto.response.HoSoHocSinhResponse.*;
import com.example.highschool_management.dto.response.TrangKetQua;
import com.example.highschool_management.service.HoSoHocSinhService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class HoSoHocSinhController {
    private final HoSoHocSinhService service;

    @GetMapping("/students")
    public TrangKetQua<KetQuaTim> tim(@RequestParam(defaultValue = "") String q,
                                      @RequestParam(required = false) Long yearId,
                                      @RequestParam(required = false) Integer grade,
                                      @RequestParam(required = false) Long classId,
                                      @RequestParam(required = false) LocalDate asOf,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "20") int size,
                                      Authentication auth) {
        return service.tim(new BoLoc(q, yearId, grade, classId, asOf), page, size, auth.getName());
    }

    @GetMapping("/students/{id}")
    public HoSoHocSinhResponse xem(@PathVariable long id, @RequestParam(required = false) Long yearId,
                                  Authentication auth) {
        return service.xem(id, yearId, auth.getName());
    }

    @PatchMapping("/students/{id}")
    public HocSinh sua(@PathVariable long id, @RequestParam long yearId,
                       @Valid @RequestBody SuaHocSinhRequest request, Authentication auth) {
        return service.sua(id, yearId, request, auth.getName());
    }

    @PostMapping("/transfers")
    @ResponseStatus(HttpStatus.CREATED)
    public ChuyenLop chuyen(@Valid @RequestBody ChuyenLopRequest request,
                            @RequestHeader(value = "Idempotency-Key", required = false) String key,
                            Authentication auth) {
        return service.chuyen(request, key, auth.getName());
    }

    @GetMapping("/students/{id}/registrations")
    public List<DangKy> xemDangKy(@PathVariable long id, @RequestParam long termId, Authentication auth) {
        return service.xemDangKy(id, termId, auth.getName());
    }

    @PutMapping("/students/{id}/registrations")
    public List<DangKy> luuDangKy(@PathVariable long id, @Valid @RequestBody DangKyMonRequest request,
                                  Authentication auth) {
        return service.luuDangKy(id, request, auth.getName());
    }
}
