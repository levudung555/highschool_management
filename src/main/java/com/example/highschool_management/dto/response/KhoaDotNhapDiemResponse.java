package com.example.highschool_management.dto.response;

import com.example.highschool_management.enums.TrangThaiDotNhapDiem;
import lombok.Builder;
import lombok.Data;
import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@Builder
public class KhoaDotNhapDiemResponse {
    @JsonProperty("ma_dinh_danh")
    private Long maDinhDanh;

    @JsonProperty("phien_ban")
    private Integer phienBan;

    @JsonProperty("dang_khoa")
    private Boolean dangKhoa;

    @JsonProperty("trang_thai")
    private TrangThaiDotNhapDiem trangThai;
}
