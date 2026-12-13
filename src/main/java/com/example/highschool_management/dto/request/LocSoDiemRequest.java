package com.example.highschool_management.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class LocSoDiemRequest {
    @Positive
    @JsonProperty("ma_mon_lop_hoc_ky")
    private Long maMonLopHocKy;

    @Positive
    @JsonProperty("ma_dot_nhap_diem")
    private Long maDotNhapDiem;
}
