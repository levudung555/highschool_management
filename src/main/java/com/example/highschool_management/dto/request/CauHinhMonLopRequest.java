package com.example.highschool_management.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record CauHinhMonLopRequest(
        @NotNull @Positive Long termId,
        @NotNull @Positive Integer version,
        @NotNull List<@NotNull @Valid Mon> items) {
    public record Mon(@NotNull @Positive Long subjectId){}
}
