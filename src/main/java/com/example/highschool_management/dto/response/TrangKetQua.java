package com.example.highschool_management.dto.response;

import java.util.List;

public record TrangKetQua<T>(
        List<T> items,
        long total,
        int page,
        int size
) {}
