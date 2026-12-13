package com.example.highschool_management.dto.request;

import jakarta.validation.constraints.*;

public record HuyKetChuyenRequest(
        @NotBlank @Size(max = 1000) String reason,
        @NotNull @Positive Integer version
) {}
