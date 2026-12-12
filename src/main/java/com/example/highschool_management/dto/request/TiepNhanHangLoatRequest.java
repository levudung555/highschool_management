package com.example.highschool_management.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record TiepNhanHangLoatRequest(

        @NotEmpty(message = "Vui lòng chọn ít nhất một học sinh")
        @Size(max = 1000, message = "Tối đa 1000 học sinh mỗi lần")
        List<@NotNull @Positive Long> danhSachMaHocSinh

) {}