package com.example.highschool_management.dto.response;

import java.time.LocalDate;

public record KhoaDiemDanhResponse(
        long sessionId, long classId, LocalDate day, String shift,
        boolean locked, LocalDate unlockedOn, int version
) {}
