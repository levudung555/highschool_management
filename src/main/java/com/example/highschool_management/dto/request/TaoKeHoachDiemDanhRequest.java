package com.example.highschool_management.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.util.List;

public record TaoKeHoachDiemDanhRequest(
        @Positive long yearId,
        @NotEmpty List<@NotNull @Positive Long> classIds,
        @NotEmpty List<@NotNull @Min(1) @Max(7) Integer> weekdays,
        @NotEmpty List<@NotNull @Pattern(regexp = "AM|PM") String> shifts,
        List<@NotNull LocalDate> excludedDays) {
    public TaoKeHoachDiemDanhRequest {
        excludedDays = excludedDays == null ? List.of() : excludedDays;
    }
}
