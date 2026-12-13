package com.example.highschool_management.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PhanLopResponse(LocalDate starts, List<Dong> items, String previewToken) {
    public record Dong(long studentYearId, String maNghiepVu, String hoTen,
                       BigDecimal diemTuyenSinh, long classId, String tenLop, int soMonTheoKy) {}

    public record KetQua(List<Long> membershipIds) {}

    public record ThanhVien(long membershipId, long studentYearId, String maNghiepVu, String hoTen,
                            LocalDate ngaySinh, String nguonTiepNhan, String thamChieuHoSoNguon,
                            LocalDate starts, LocalDate ends) {}
}
