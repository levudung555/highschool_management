package com.example.highschool_management.dto.response;

import com.example.highschool_management.enums.LoaiCotDiem;
import lombok.Builder;
import lombok.Data;
import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@Builder
public class CotDiemResponse {
    @JsonProperty("ma_dinh_danh")
    private Long maDinhDanh;

    @JsonProperty("ma_nghiep_vu")
    private String maNghiepVu;

    private LoaiCotDiem loai;
}
