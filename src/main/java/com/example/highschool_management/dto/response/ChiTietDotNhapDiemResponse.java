package com.example.highschool_management.dto.response;

import com.example.highschool_management.enums.TrangThaiDotNhapDiem;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonProperty;

@Builder
@Data
public class ChiTietDotNhapDiemResponse {
    @JsonProperty("ma_dinh_danh")
    private Long maDinhDanh;

    @JsonProperty("phien_ban")
    private Integer phienBan;

    @JsonProperty("ma_nam_hoc")
    private Long maNamHoc;

    @JsonProperty("nam_hoc")
    private String namHoc;

    @JsonProperty("ma_hoc_ky")
    private Long maHocKy;

    @JsonProperty("so_thu_tu_hoc_ky")
    private Integer soThuTuHocKy;

    @JsonProperty("ten")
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

    @JsonProperty("danh_sach_mon_hoc")
    private List<MonHocCotDiemResponse> danhSachMonHoc;
}
