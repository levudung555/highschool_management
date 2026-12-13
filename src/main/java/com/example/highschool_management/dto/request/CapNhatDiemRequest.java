package com.example.highschool_management.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record CapNhatDiemRequest(
        @NotNull @PositiveOrZero @Digits(integer = 3, fraction = 2) BigDecimal diemTuyenSinh,
        @NotNull @Positive Integer phienBan
) {}
