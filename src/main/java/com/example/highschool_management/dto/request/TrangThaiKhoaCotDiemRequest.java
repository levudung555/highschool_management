package com.example.highschool_management.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class TrangThaiKhoaCotDiemRequest {
    @NotNull
    @Positive
    @JsonProperty("ma_cot_diem_ap_dung_cho_lop")
    private Long maCotDiemApDungChoLop;

    @NotNull
    @JsonProperty("dang_khoa")
    private Boolean dangKhoa;

    @NotNull
    @Min(0)
    @JsonProperty("phien_ban")
    private Integer phienBan;
}
