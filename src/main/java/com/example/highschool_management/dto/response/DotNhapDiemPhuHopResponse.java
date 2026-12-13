package com.example.highschool_management.dto.response;

import com.example.highschool_management.enums.TrangThaiDotNhapDiem;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;
import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DotNhapDiemPhuHopResponse {
    @JsonProperty("ma_dinh_danh")
    private Long maDinhDanh;

    private String ten;

    @JsonProperty("ngay_bat_dau")
    private LocalDate ngayBatDau;

    @JsonProperty("ngay_ket_thuc")
    private LocalDate ngayKetThuc;

    @JsonProperty("cho_phep_nhap_sau_han")
    private Boolean choPhepNhapSauHan;

    private TrangThaiDotNhapDiem trangThai;

    @JsonProperty("danh_sach_cot_diem_duoc_nhap")
    private List<Long> danhSachCotDiemDuocNhap;
}
