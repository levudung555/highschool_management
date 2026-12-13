package com.example.highschool_management.dto.request;

import com.example.highschool_management.enums.GiaiDoanTongHop;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class ChotTongHopRequest {
    @NotNull
    @Positive
    @JsonProperty("ma_lop")
    private Long maLop;

    @NotNull
    @JsonProperty("giai_doan_tong_hop")
    private GiaiDoanTongHop giaiDoanTongHop;

    @NotBlank
    @JsonProperty("preview_token")
    @JsonAlias("previewToken")
    private String previewToken;
}
