package com.example.highschool_management.dto.response;

import java.time.LocalDate;

public record NamHocResponse(
        int id,
        String code,
        LocalDate starts,
        LocalDate ends,
        int version
) {}
