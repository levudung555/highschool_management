package com.example.highschool_management.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

public record DiemDanhRequest(
        @NotNull @Positive Long classId,
        @NotNull LocalDate day,
        @NotNull @Pattern(regexp = "AM|PM", message = "Chọn AM hoặc PM") String shift,
        @NotEmpty List<@NotNull @Valid Dong> items
) {
    public record Dong(
            @NotNull @Positive Long studentYearId,
            @NotNull @Pattern(regexp = "PRESENT|P|K", message = "Chọn PRESENT, P hoặc K") String status,
            @NotNull @PositiveOrZero Integer version
    ) {}
}
