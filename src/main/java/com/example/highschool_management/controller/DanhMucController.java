package com.example.highschool_management.controller;

import com.example.highschool_management.dto.response.CanBoResponse;
import com.example.highschool_management.dto.response.MonHocResponse;
import com.example.highschool_management.dto.response.TrangKetQua;
import com.example.highschool_management.service.DanhMucService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class DanhMucController {

    private final DanhMucService danhMucService;

    public DanhMucController(DanhMucService danhMucService) {
        this.danhMucService = danhMucService;
    }

    @GetMapping("/subjects")
    public TrangKetQua<MonHocResponse> layMonHoc(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {
        return danhMucService.layMonHoc(q, page, size);
    }

    @GetMapping("/staff")
    public TrangKetQua<CanBoResponse> layCanBo(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {
        return danhMucService.layCanBo(q, page, size);
    }
}