package com.example.highschool_management.dto.response;

import java.time.LocalDate;
import java.util.List;

public record HoSoHocSinhResponse(HocSinh student, List<NamHoc> years) {
    public record HocSinh(long studentId, String code, String name, LocalDate birth, String contact, int version) {}

    public record NamHoc(long studentYearId, long yearId, String yearCode, String status, String source,
                         String sourceRef, List<QuaTrinh> memberships) {}

    public record QuaTrinh(long membershipId, long classId, String className, int grade,
                           LocalDate starts, LocalDate ends, String reason, int version) {}

    public record KetQuaTim(long studentId, String code, String name, LocalDate birth, Long studentYearId,
                            Long yearId, Long classId, String className, Integer grade) {}

    public record DangKy(long subjectId, String subjectName, String status, String basis,
                         int version, boolean needsReview) {}

    public record MonThayDoi(long termId, long subjectId, boolean inTargetClass) {}

    public record ChuyenLop(long studentYearId, QuaTrinh previous, QuaTrinh current, List<MonThayDoi> review) {}
}
