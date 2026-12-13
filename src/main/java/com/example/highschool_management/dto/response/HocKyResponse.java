package com.example.highschool_management.dto.response;

import java.time.LocalDate;

public record HocKyResponse(
        int id,
        int yearId,
        int num,
        LocalDate starts,
        LocalDate ends,
        int version
) {}