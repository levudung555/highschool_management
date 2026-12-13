package com.example.highschool_management.dto.response;

import com.example.highschool_management.enums.LoaiCotDiem;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class KhoaCotDiemResponse {
    @JsonProperty("ma_cot_diem_ap_dung_cho_lop")
    private Long maCotDiemApDungChoLop;

    @JsonProperty("ma_cot_diem")
    private Long maCotDiem;

    @JsonProperty("ma_nghiep_vu")
    private String maNghiepVu;

    private LoaiCotDiem loai;

    @JsonProperty("dang_khoa")
    private Boolean dangKhoa;

    @JsonProperty("phien_ban")
    private Integer phienBan;
}
