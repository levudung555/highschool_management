package com.example.highschool_management.dto.request;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record SuaHocSinhRequest(
        @Size(max = 255) String name,
        @Past(message = "Ngày sinh phải trước hôm nay") LocalDate birth,
        @Size(max = 1000) String contact,
        @NotNull @Positive Integer version
) {}
