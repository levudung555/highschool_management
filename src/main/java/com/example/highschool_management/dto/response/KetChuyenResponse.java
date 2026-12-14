package com.example.highschool_management.dto.response;

import java.time.LocalDate;
import java.util.List;

public record KetChuyenResponse(long sourceClassId, long targetYearId, LocalDate starts,
                                List<Dong> items, String previewToken) {
    public record HocSinh(long studentYearId, String code, String name, String decision,
                          Long summaryId, String summaryStatus, Long rolloverId, Integer version, Long targetClassId,
                          boolean needsReview) {}

    public record Dong(long studentYearId, String code, String name, String decision,
                       long targetClassId, String targetClassName, List<Loi> issues) {}

    public record Loi(String field, String code, String message) {}
    public record KetQua(List<Long> rolloverIds) {}
    public record DaHuy(long rolloverId, String status, int version) {}
}
