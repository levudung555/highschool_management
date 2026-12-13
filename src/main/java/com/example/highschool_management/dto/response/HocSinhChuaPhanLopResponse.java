package com.example.highschool_management.dto.response;

import java.time.LocalDate;
import java.math.BigDecimal;

public record HocSinhChuaPhanLopResponse(
        long maHoSoTheoNam,
        long maHocSinh,
        String maNghiepVu,
        String hoTen,
        LocalDate ngaySinh,
        String thamChieuHoSoNguon,
        BigDecimal diemTuyenSinh,
        int phienBan
) {}
