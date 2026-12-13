package com.example.highschool_management.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PhanCongGiangDayRequest (
    @NotNull(message = "Thiếu danh sách giáo viên")
    List<@NotNull @Positive Long> staffIds,

    @NotNull(message = "Thiếu phiên bản")
    @Positive
    Integer version,

    @Size(max = 100)
    String reason
    ){}
