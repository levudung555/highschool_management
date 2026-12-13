package com.example.highschool_management.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class KhoaRenLuyenRequest {
    @NotNull
    @Positive
    @JsonProperty("ma_lop")
    private Long maLop;

    @NotNull
    @Positive
    @JsonProperty("ma_hoc_ky")
    private Long maHocKy;

    @JsonProperty("khoa_nhan_xet")
    private Boolean khoaNhanXet;

    @JsonProperty("khoa_muc_ren_luyen")
    private Boolean khoaMucRenLuyen;

    @NotNull
    @Min(0)
    @JsonProperty("phien_ban")
    private Integer phienBan;

    @NotBlank
    @Size(max = 500)
    @JsonProperty("ly_do")
    private String lyDo;
}
