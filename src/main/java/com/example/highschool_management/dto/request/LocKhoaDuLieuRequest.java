package com.example.highschool_management.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import org.springframework.web.bind.annotation.BindParam;

@Data
public class LocKhoaDuLieuRequest {
    @NotNull
    @Positive
    @JsonProperty("ma_hoc_ky")
    private Long maHocKy;

    @NotNull
    @Positive
    @JsonProperty("ma_lop")
    private Long maLop;

    public LocKhoaDuLieuRequest(
            @BindParam("ma_lop") Long maLop, @BindParam("ma_hoc_ky") Long maHocKy) {
        this.maLop = maLop;
        this.maHocKy = maHocKy;
    }
}
