package com.example.highschool_management.dto.response;

import com.example.highschool_management.enums.TrangThaiDotNhapDiem;

import java.time.LocalDate;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonProperty;

public record DotNhapDiemResponse(
        @JsonProperty("ma_dinh_danh")
        Long maDinhDanh,

        @JsonProperty("phien_ban")
        Integer phienBan,

        @JsonProperty("ma_hoc_ky")
        Long maHocKy,

        @JsonProperty("ten") String ten,

        @JsonProperty("ngay_bat_dau")
        LocalDate ngayBatDau,

        @JsonProperty("ngay_ket_thuc")
        LocalDate ngayKetThuc,

        @JsonProperty("dang_khoa")
        Boolean dangKhoa,

        @JsonProperty("cho_phep_nhap_sau_han")
        Boolean choPhepNhapSauHan,
        @JsonProperty("trang_thai")
        TrangThaiDotNhapDiem trangThai,

        @JsonProperty("danh_sach_cot_diem")
        List<Long> danhSachCotDiem
) {
}
