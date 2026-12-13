package com.example.highschool_management.dto.request;

import com.example.highschool_management.enums.GiaiDoanTongHop;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class XemTruocTongHopRequest {
    @NotNull
    @Positive
    @JsonProperty("ma_lop")
    private Long maLop;

    @NotNull
    @JsonProperty("giai_doan_tong_hop")
    private GiaiDoanTongHop giaiDoanTongHop;
}
