package com.example.highschool_management.dto.response;

import com.example.highschool_management.enums.KetQuaDanhGiaMonHoc;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DiemHocSinhResponse {
    @JsonProperty("ma_dinh_danh")
    private Long maDinhDanh;

    @JsonProperty("ma_ho_so_hoc_sinh_theo_nam")
    private Long maHoSoHocSinhTheoNam;

    @JsonProperty("ma_cot_diem")
    private Long maCotDiem;

    @JsonProperty("ma_mon_lop_hoc_ky")
    private Long maMonLopHocKy;

    @JsonProperty("ma_dot_nhap_diem")
    private Long maDotNhapDiem;

    @JsonProperty("diem_so")
    private BigDecimal diemSo;

    @JsonProperty("ket_qua_dat_hoac_chua_dat")
    private KetQuaDanhGiaMonHoc ketQuaDatHoacChuaDat;

    @JsonProperty("ghi_chu")
    private String ghiChu;

    @JsonProperty("phien_ban")
    private Integer phienBan;

    @JsonProperty("duoc_phep_sua")
    private Boolean duocPhepSua;

    @JsonProperty("ly_do_khong_duoc_sua")
    private String lyDoKhongDuocSua;
}
