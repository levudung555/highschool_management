package com.example.highschool_management.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class LocDotNhapDiemPhuHopRequest {
    @NotNull
    @Positive
    @JsonProperty("ma_mon_lop_hoc_ky")
    private Long maMonLopHocKy;
}
