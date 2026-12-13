package com.example.highschool_management.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import lombok.Data;

@Data
public class UpdateDotNhapDiemRequest {
    @NotNull
    @Positive
    @com.fasterxml.jackson.annotation.JsonProperty("phien_ban")
    private Integer phienBan;

    @com.fasterxml.jackson.annotation.JsonProperty("ten")
    @Size(max = 200)
    private String ten;

    @com.fasterxml.jackson.annotation.JsonProperty("ngay_bat_dau")
    private LocalDate ngayBatDau;

    @com.fasterxml.jackson.annotation.JsonProperty("ngay_ket_thuc")
    private LocalDate ngayKetThuc;

    @com.fasterxml.jackson.annotation.JsonProperty("cho_phep_nhap_sau_han")
    private Boolean choPhepNhapSauHan;

    @Size(min = 1, max = 500)
    @com.fasterxml.jackson.annotation.JsonProperty("danh_sach_cot_diem")
    private List<@NotNull @Positive Long> danhSachCotDiem;
}
