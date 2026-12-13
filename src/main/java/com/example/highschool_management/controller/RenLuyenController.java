package com.example.highschool_management.controller;

import com.example.highschool_management.service.RenLuyenService;
import com.example.highschool_management.service.RenLuyenService.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/conduct")
public class RenLuyenController {
    private final RenLuyenService service;

    @GetMapping
    public Phieu xem(@RequestParam long classId, @RequestParam long termId, Authentication auth) {
        return service.xem(classId, termId, auth.getName());
    }

    @PatchMapping
    public Phieu luu(@Valid @RequestBody YeuCau req, Authentication auth) {
        return service.luu(req, auth.getName());
    }
}
