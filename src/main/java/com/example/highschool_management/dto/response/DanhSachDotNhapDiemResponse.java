package com.example.highschool_management.dto.response;

import com.example.highschool_management.enums.TrangThaiDotNhapDiem;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import com.fasterxml.jackson.annotation.JsonProperty;

@Builder
@Data
public class DanhSachDotNhapDiemResponse {
    @JsonProperty("ma_dinh_danh")
    private Long maDinhDanh;

    @JsonProperty("phien_ban")
    private Integer phienBan;

    @JsonProperty("ma_hoc_ky")
    private Long maHocKy;

    @com.fasterxml.jackson.annotation.JsonProperty("ten")
    private String ten;

    @JsonProperty("ngay_bat_dau")
    private LocalDate ngayBatDau;

    @JsonProperty("ngay_ket_thuc")
    private LocalDate ngayKetThuc;

    @JsonProperty("dang_khoa")
    private Boolean dangKhoa;

    @JsonProperty("cho_phep_nhap_sau_han")
    private Boolean choPhepNhapSauHan;

    @JsonProperty("trang_thai")
    private TrangThaiDotNhapDiem trangThai;

    @JsonProperty("so_luong_cot_diem")
    private Integer soLuongCotDiem;
}
