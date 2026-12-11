package com.example.highschool_management.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record TaoHocKyRequest(
        @NotNull(message = "Vui lòng nhập số thứ tự học kỳ")
        @Min(value = 1, message = "Học kỳ chỉ nhận giá trị 1 hoặc 2")
        @Max(value = 2, message = "Học kỳ chỉ nhận giá trị 1 hoặc 2")
        Integer num,

        @NotNull(message = "Vui lòng nhập ngày bắt đầu học kỳ")
        LocalDate starts,

        @NotNull(message = "Vui lòng nhập ngày kết thúc học kỳ")
        LocalDate ends
) {}