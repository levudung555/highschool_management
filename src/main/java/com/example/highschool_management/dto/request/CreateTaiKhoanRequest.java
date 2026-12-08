package com.example.highschool_management.dto.request;

import com.example.highschool_management.enums.EnumType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateTaiKhoanRequest(
        @NotBlank String maNghiepVu,
    @NotBlank
    String tenCanBo,
    @NotBlank
    @Size(min = 3, max = 50)
    String tenDangNhap,
    @NotBlank @Size(min = 8)
    String matKhau,
    @NotNull
    EnumType vaiTro
) {
}
