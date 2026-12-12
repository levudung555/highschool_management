package com.example.highschool_management.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PhanCongChuNhiemRequest (
    @NotNull(message = "Vui lòng chọn học kỳ")
    @Positive
    Long termId,

    @NotNull(message = "Vui lòng chọn giáo viên")
    @Positive
    Long staffId,

    @NotNull(message = "vui lòng chọn phiên bản")
    @Min(0)
    Integer version,

    boolean confirm,

    @Size(max = 500)
    String reason //Lí do thay đổi
    ){ }
