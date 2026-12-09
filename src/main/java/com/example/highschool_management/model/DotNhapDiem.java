package com.example.highschool_management.model;

import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;

@Getter
@Setter
public class DotNhapDiem {
    @com.fasterxml.jackson.annotation.JsonProperty("ma_dinh_danh")
    private Integer ma_dinh_danh;

    @com.fasterxml.jackson.annotation.JsonProperty("phien_ban")
    private Integer phien_ban;

    private Integer ma_hoc_ky;

    private String ten;

    private LocalDate ngay_bat_dau;

    private LocalDate ngay_ket_thuc;

    private Boolean dang_khoa;

    private Boolean cho_phep_nhap_sau_han;

}
