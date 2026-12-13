package com.example.highschool_management.dto.response;

import java.util.List;

public record CauHinhMonLopResponse(
        long classId,
        long termId,
        int version,
        List<Mon> items
) {
    public record Mon(
            long offeringId,
            long subjectId,
            String subjectName,
            List<Cot> slots
    ) {}

    public record Cot(
            long templateSlotId,
            long slotId,
            String code,
            String kind
    ) {}
}