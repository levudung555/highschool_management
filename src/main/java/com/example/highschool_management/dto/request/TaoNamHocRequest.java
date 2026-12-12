package com.example.highschool_management.dto.request;

import java.time.LocalDate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record TaoNamHocRequest(
        @NotBlank(message = "Mã năm học không được để trống")
        String code,

        @NotNull(message = "Vui lòng nhập ngày bắt đầu")
        LocalDate starts,

        @NotNull(message = "Vui lòng nhập ngày kết thúc")
        LocalDate ends
) {}