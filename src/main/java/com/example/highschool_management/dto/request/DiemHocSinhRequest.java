package com.example.highschool_management.dto.request;

import com.example.highschool_management.enums.KetQuaDanhGiaMonHoc;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import lombok.Data;

@Data
public class DiemHocSinhRequest {
    @NotNull
    @Positive
    @JsonProperty("ma_ho_so_hoc_sinh_theo_nam")
    private Long maHoSoHocSinhTheoNam;

    @NotNull
    @Positive
    @JsonProperty("ma_cot_diem")
    private Long maCotDiem;

    @DecimalMin("0.0")
    @DecimalMax("10.0")
    @Digits(integer = 2, fraction = 1)
    @JsonProperty("diem_so")
    private BigDecimal diemSo;

    @JsonProperty("ket_qua_dat_hoac_chua_dat")
    private KetQuaDanhGiaMonHoc ketQuaDatHoacChuaDat;

    @JsonProperty("ghi_chu")
    private String ghiChu;

    @JsonIgnore private boolean ghiChuDuocTruyen;

    @JsonSetter("ghi_chu")
    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
        this.ghiChuDuocTruyen = true;
    }

    @NotNull
    @Min(0)
    @JsonProperty("phien_ban")
    private Integer phienBan;
}
