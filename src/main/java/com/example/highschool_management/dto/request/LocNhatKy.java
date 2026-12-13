package com.example.highschool_management.dto.request;

import java.time.LocalDate;
import jakarta.validation.constraints.*;

public record LocNhatKy(
        LocalDate from, LocalDate to,
        @Size(max=120) String actor, @Size(max=120) String entity,
        @Size(max=120) String action, @Size(max=150) String q,
        @Min(0) Integer page, @Min(1) @Max(100) Integer size) {
    public LocNhatKy {
        if (page == null) page = 0;
        if (size == null) size = 20;
    }
}
