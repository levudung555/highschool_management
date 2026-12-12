package com.example.highschool_management.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;
import java.math.BigDecimal;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;

public record TiepNhanHangLoatRequest(

        @NotEmpty(message = "Vui lòng chọn ít nhất một học sinh")
        @Size(max = 1000, message = "Tối đa 1000 học sinh mỗi lần")
        List<@NotNull @Positive Long> danhSachMaHocSinh,

        @Size(max = 1000)
        Map<@Positive Long, @NotNull @PositiveOrZero @Digits(integer = 3, fraction = 2) BigDecimal> diemTheoId

) {}
