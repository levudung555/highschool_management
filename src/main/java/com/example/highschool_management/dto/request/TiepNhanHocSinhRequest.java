package com.example.highschool_management.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TiepNhanHocSinhRequest(
        @NotBlank(message = "Vui lòng nhập mã học sinh")
        @Size(max = 255, message = "Mã học sinh tối đa 255 ký tự")
        String maNghiepVu,

        @NotBlank(message = "Vui lòng nhập họ tên")
        String hoTen,

        @NotNull(message = "Vui lòng nhập ngày sinh")
        LocalDate ngaySinh,

        String thamChieuHoSoNguon
) {}