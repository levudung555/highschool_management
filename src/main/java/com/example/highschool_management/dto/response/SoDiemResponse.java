package com.example.highschool_management.dto.response;

import com.example.highschool_management.enums.HinhThucDanhGia;
import com.example.highschool_management.enums.TrangThaiDotNhapDiem;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;
import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SoDiemResponse {
    @JsonProperty("ma_nam_hoc")
    private Long maNamHoc;

    @JsonProperty("nam_hoc")
    private String namHoc;

    @JsonProperty("ma_hoc_ky")
    private Long maHocKy;

    @JsonProperty("so_thu_tu_hoc_ky")
    private Integer soThuTuHocKy;

    @JsonProperty("ma_lop")
    private Long maLop;

    @JsonProperty("ten_lop")
    private String tenLop;

    @JsonProperty("ma_mon_hoc")
    private Long maMonHoc;

    @JsonProperty("ten_mon_hoc")
    private String tenMonHoc;

    @JsonProperty("ma_mon_lop_hoc_ky")
    private Long maMonLopHocKy;

    @JsonProperty("hinh_thuc_danh_gia")
    private HinhThucDanhGia hinhThucDanhGia;

    @JsonProperty("ma_dot_nhap_diem")
    private Long maDotNhapDiem;

    @JsonProperty("ten_dot_nhap_diem")
    private String tenDotNhapDiem;

    @JsonProperty("trang_thai_dot_nhap_diem")
    private TrangThaiDotNhapDiem trangThaiDotNhapDiem;

    @JsonProperty("ngay_chot_danh_sach")
    private LocalDate ngayChotDanhSach;

    @JsonProperty("so_luong_hoc_sinh")
    private Integer soLuongHocSinh;

    @JsonProperty("danh_sach_cot_diem")
    private List<CotDiemSoDiemResponse> danhSachCotDiem;

    @JsonProperty("danh_sach_hoc_sinh")
    private List<HocSinhSoDiemResponse> danhSachHocSinh;
}
