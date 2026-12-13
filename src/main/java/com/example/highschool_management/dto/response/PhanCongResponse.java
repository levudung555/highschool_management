package com.example.highschool_management.dto.response;

import java.util.List;

public record PhanCongResponse(
        long classId,
        long termId,

        ChuNhiem homeroom,
        List<MonGiangDay> subjects
) {
    public record ChuNhiem(
            Long staffId,
            String staffName,
            int version
    ){}
    public record GiaoVien(
            long staffId,
            String staffName
    ){}
    public record MonGiangDay(
            long offeringId,
            long subjectId,
            String subjectName,
            int version,
            List<GiaoVien> teachers
    ){}
}
