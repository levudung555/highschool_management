package com.example.highschool_management.dto.request;

import com.example.highschool_management.enums.LoaiDanhGiaLai;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class TaoDanhGiaLaiRequest {
    @NotNull
    @Positive
    @JsonProperty("ma_ho_so_hoc_sinh_theo_nam")
    private Long maHoSoHocSinhTheoNam;

    @NotNull private LoaiDanhGiaLai loai;

    @Positive
    @JsonProperty("ma_mon_hoc")
    private Long maMonHoc;

    @NotBlank
    @JsonProperty("gia_tri_danh_gia")
    private String giaTriDanhGia;

    @NotBlank
    @JsonProperty("can_cu")
    private String canCu;
}
