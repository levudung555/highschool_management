package com.example.highschool_management.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record LuuCotMauRequest(
        @NotNull
        @Pattern(regexp = "TX|GK|CK", message = "Loại cột phải là TX, GK hoặc CK")
        String kind
) {}