package com.example.highschool_management.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record TaoLopHocRequest(
        @NotBlank(message = "Tên lớp không được để trống")
        String name,

        @NotNull(message = "Vui lòng chọn khối lớp")
        @Min(value = 10, message = "Khối lớp phải từ 10 đến 12")
        @Max(value = 12, message = "Khối lớp phải từ 10 đến 12")
        Integer grade,

        @Min(value = 1, message = "Sĩ số tối đa phải lớn hơn 0")
        Integer siSoToiDa
) {}
