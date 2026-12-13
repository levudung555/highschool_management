package com.example.highschool_management.dto.request;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class KhoaDotNhapDiemRequest {
    @NotNull
    @Positive
    @JsonProperty("phien_ban")
    private Integer phienBan;

    @NotNull
    @JsonProperty("dang_khoa")
    private Boolean dangKhoa;

    @NotBlank
    @Size(max = 500)
    @JsonProperty("ly_do")
    @JsonAlias("lyDo")
    private String lyDo;
}
