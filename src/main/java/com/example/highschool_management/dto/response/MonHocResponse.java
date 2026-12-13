package com.example.highschool_management.dto.response;

public record MonHocResponse(
        int id,
        String code,
        String name,
        String mode,
        int version
) {}