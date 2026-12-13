package com.example.highschool_management.controller;

import com.example.highschool_management.service.BaoCaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class BaoCaoController {
    private final BaoCaoService service;

    @GetMapping("/class-results")
    public BaoCaoService.Bang xem(@RequestParam long classId, @RequestParam String stage) {
        return service.xem(classId,stage);
    }

    @GetMapping("/class-results.xlsx")
    public ResponseEntity<byte[]> xuat(@RequestParam long classId, @RequestParam String stage,
                                      @RequestParam String reportToken) throws java.io.IOException {
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=bang-diem.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(service.xuat(classId,stage,reportToken));
    }
}
