package com.example.highschool_management.dto.request;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record KhoaDiemDanhRequest(
        @NotNull @Positive Long classId,
        @NotNull LocalDate day,
        @NotNull @Pattern(regexp = "AM|PM") String shift,
        @NotNull Boolean locked,
        @NotNull @Positive Integer version,
        @NotBlank @Size(max = 1000) String reason
) {}
