package com.example.highschool_management.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class KhoaDotNhapDiemRequest {
    @NotNull @Positive
    @com.fasterxml.jackson.annotation.JsonProperty("phien_ban")
    private Integer phienBan;

    @NotNull
    @com.fasterxml.jackson.annotation.JsonProperty("dang_khoa")
    private Boolean dangKhoa;

    @NotBlank @Size(max = 500)
    private String lyDo;
}
