package com.example.highschool_management.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Data;

@Data
public class KhoaCotDiemRequest {
    @NotNull
    @Positive
    @JsonProperty("ma_lop")
    private Long maLop;

    @NotNull
    @Positive
    @JsonProperty("ma_hoc_ky")
    private Long maHocKy;

    @Valid
    @NotEmpty
    @Size(max = 500)
    @JsonProperty("danh_sach_cot_diem")
    private List<@NotNull @Valid TrangThaiKhoaCotDiemRequest> danhSachCotDiem;

    @NotBlank
    @Size(max = 500)
    @JsonProperty("ly_do")
    private String lyDo;
}
