package com.example.highschool_management.dto.response;

public record LopHocResponse(
        int id,
        int yearId,
        String name,
        int grade,
        int version,
        int siSoToiDa
) {}
