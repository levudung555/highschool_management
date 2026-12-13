package com.example.highschool_management.controller;

import com.example.highschool_management.dto.request.LocNhatKy;
import com.example.highschool_management.dto.response.NhatKyResponse;
import com.example.highschool_management.service.TraCuuNhatKyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/audit-logs")
public class NhatKyController {
    private final TraCuuNhatKyService service;

    @GetMapping
    public NhatKyResponse tim(@Valid @ModelAttribute LocNhatKy filter, Authentication auth) {
        return service.tim(auth.getName(), filter);
    }

    @GetMapping("/{id}")
    public NhatKyResponse.ChiTiet chiTiet(@PathVariable long id, Authentication auth) {
        return service.chiTiet(auth.getName(), id);
    }
}
