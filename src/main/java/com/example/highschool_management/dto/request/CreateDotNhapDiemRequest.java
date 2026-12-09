package com.example.highschool_management.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class CreateDotNhapDiemRequest {

    @NotNull
    @Positive
    @com.fasterxml.jackson.annotation.JsonProperty("ma_hoc_ky")
    private Long maHocKy;

    @NotBlank
    @Size(max = 200)
    private String ten;

    @com.fasterxml.jackson.annotation.JsonProperty("ngay_bat_dau")
    private LocalDate ngayBatDau;

    @NotNull
    @com.fasterxml.jackson.annotation.JsonProperty("ngay_ket_thuc")
    private LocalDate ngayKetThuc;

    @com.fasterxml.jackson.annotation.JsonProperty("cho_phep_nhap_sau_han")
    private Boolean choPhepNhapSauHan = false;

    @NotEmpty
    @Size(max = 500)
    @com.fasterxml.jackson.annotation.JsonProperty("danh_sach_cot_diem")
    private List<@NotNull @Positive Long> danhSachCotDiem;
}
