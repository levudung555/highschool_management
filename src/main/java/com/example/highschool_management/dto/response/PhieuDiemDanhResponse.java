package com.example.highschool_management.dto.response;

import java.time.LocalDate;
import java.util.List;

public record PhieuDiemDanhResponse(
        long classId, long termId, long sessionId, LocalDate day, String shift,
        boolean countsForYear, boolean readOnly, List<Dong> items
) {
    // Chưa ghi lần nào thì status = null và version = 0.
    public record Dong(long studentYearId, String code, String name, String status, int version) {}
}
