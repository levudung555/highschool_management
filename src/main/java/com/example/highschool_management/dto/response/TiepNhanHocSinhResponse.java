package com.example.highschool_management.dto.response;

public record TiepNhanHocSinhResponse(
        long maHoSoTheoNam,
        long maHocSinh,
        long maNamHoc,
        boolean moiTiepNhan,
        String maNghiepVu
) {}
