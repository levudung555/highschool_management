package com.example.highschool_management.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;
import lombok.Data;

@Data
public class LuuDiemRequest {
    @NotNull
    @Positive
    @JsonProperty("ma_mon_lop_hoc_ky")
    private Long maMonLopHocKy;

    @NotNull
    @Positive
    @JsonProperty("ma_dot_nhap_diem")
    private Long maDotNhapDiem;

    @Valid
    @NotEmpty
    @JsonProperty("danh_sach_diem")
    private List<@NotNull @Valid DiemHocSinhRequest> danhSachDiem;
}
