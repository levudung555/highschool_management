package com.example.highschool_management.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.Set;

public record ApDungCotMauRequest(
        @NotEmpty(message = "Hãy chọn ít nhất một cột mẫu")
        Set<@NotNull @Pattern(regexp = "TX1|TX2|GK|CK", message = "Cột mẫu phải là TX1, TX2, GK hoặc CK")
                String> codes
) {}
