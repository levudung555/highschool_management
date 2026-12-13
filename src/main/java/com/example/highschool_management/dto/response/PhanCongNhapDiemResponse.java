package com.example.highschool_management.dto.response;

import com.example.highschool_management.enums.HinhThucDanhGia;
import com.example.highschool_management.enums.LoaiCotDiem;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PhanCongNhapDiemResponse {
    @JsonProperty("ma_mon_lop_hoc_ky")
    private Long maMonLopHocKy;

    @JsonProperty("ma_hoc_ky")
    private Long maHocKy;

    @JsonProperty("ma_lop")
    private Long maLop;

    @JsonProperty("ten_lop")
    private String tenLop;

    @JsonProperty("ma_mon_hoc")
    private Long maMonHoc;

    @JsonProperty("ten_mon_hoc")
    private String tenMonHoc;

    @JsonProperty("hinh_thuc_danh_gia")
    private HinhThucDanhGia hinhThucDanhGia;

    @JsonProperty("danh_sach_loai_diem_duoc_nhap")
    private List<LoaiCotDiem> danhSachLoaiDiemDuocNhap;
}
