package com.example.highschool_management.dto.request;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record ChuyenLopRequest(
        @NotNull @Positive Long studentYearId,
        @NotNull @Positive Long fromClassId,
        @NotNull @Positive Long toClassId,
        @NotNull LocalDate starts,
        @NotBlank @Size(max = 1000) String reason,
        @NotNull @Positive Integer version
) {}
