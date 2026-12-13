package com.example.highschool_management.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public record KetChuyenRequest(
        @NotNull @Positive Long sourceClassId,
        @NotNull @Positive Long targetYearId,
        @NotNull LocalDate starts,
        @NotEmpty @Size(max = 1000) List<@NotNull @Valid Dong> items,
        @Size(max = 128) String previewToken
) {
    public record Dong(@NotNull @Positive Long studentYearId, @NotNull @Positive Long targetClassId) {}
}
