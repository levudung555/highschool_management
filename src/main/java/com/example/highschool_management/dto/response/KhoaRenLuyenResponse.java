package com.example.highschool_management.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class KhoaRenLuyenResponse {
    @JsonProperty("ma_lop")
    private Long maLop;

    @JsonProperty("ma_hoc_ky")
    private Long maHocKy;

    @JsonProperty("khoa_nhan_xet")
    private Boolean khoaNhanXet;

    @JsonProperty("khoa_muc_ren_luyen")
    private Boolean khoaMucRenLuyen;

    @JsonProperty("phien_ban")
    private Integer phienBan;
}
