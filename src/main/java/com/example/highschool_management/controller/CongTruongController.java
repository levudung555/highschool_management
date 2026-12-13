package com.example.highschool_management.controller;

import com.example.highschool_management.service.CongTruongService;
import com.example.highschool_management.service.CongTruongService.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class CongTruongController {
    private final CongTruongService service;

    @PostMapping("/staff")
    public void themCanBo(@Valid @RequestBody CanBoMoi req, Authentication auth) {
        service.themCanBo(req, auth.getName());
    }

    @GetMapping("/me")
    public NguoiDung toi(Authentication auth) {
        return service.thongTin(auth.getName());
    }

    @GetMapping("/accounts")
    public List<TaiKhoan> taiKhoan() {
        return service.danhSach();
    }

    @PutMapping("/accounts/{staffId}")
    public void capQuyen(@PathVariable long staffId, @Valid @RequestBody CapQuyen req, Authentication auth) {
        service.capQuyen(staffId, req, auth.getName());
    }
}
