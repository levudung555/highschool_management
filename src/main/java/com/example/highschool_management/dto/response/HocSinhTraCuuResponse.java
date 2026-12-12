package com.example.highschool_management.dto.response;

import java.time.LocalDate;

public record HocSinhTraCuuResponse(
        long maDinhDanh,
        String maNghiepVu,
        String hoTen,
        LocalDate ngaySinh
) {}