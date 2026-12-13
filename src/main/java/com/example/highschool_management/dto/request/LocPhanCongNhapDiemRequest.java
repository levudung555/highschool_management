package com.example.highschool_management.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class LocPhanCongNhapDiemRequest {
    @NotNull
    @Positive
    @JsonProperty("ma_hoc_ky")
    private Long maHocKy;

    @Positive
    @JsonProperty("ma_lop")
    private Long maLop;

    @Positive
    @JsonProperty("ma_mon_hoc")
    private Long maMonHoc;
}
