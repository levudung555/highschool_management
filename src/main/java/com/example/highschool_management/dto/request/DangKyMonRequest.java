package com.example.highschool_management.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record DangKyMonRequest(
        @NotNull @Positive Long termId,
        @NotEmpty @Size(max = 100) List<@NotNull @Valid Mon> items
) {
    public record Mon(
            @NotNull @Positive Long subjectId,
            @NotNull @Pattern(regexp = "ACTIVE|MG|KH", message = "Chọn ACTIVE, MG hoặc KH") String status,
            @Size(max = 1000) String basis,
            @NotNull @PositiveOrZero Integer version
    ) {}
}
