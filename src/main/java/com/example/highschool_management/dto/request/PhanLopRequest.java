package com.example.highschool_management.dto.request;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public record PhanLopRequest(
        @NotNull @Positive Integer yearId,
        @NotNull LocalDate starts,
        @NotEmpty @Size(max = 1000) List<@NotNull @Positive Long> studentYearIds,
        @Positive Long classId,
        @Size(max = 1000) List<@NotNull @Positive Long> classIds,
        @Size(max = 128) String previewToken
) {
    // Một lớp chỉ định là luồng thủ công. Danh sách lớp có thứ tự là luồng theo điểm.
    public boolean tuDong() {
        return classIds != null;
    }
}
