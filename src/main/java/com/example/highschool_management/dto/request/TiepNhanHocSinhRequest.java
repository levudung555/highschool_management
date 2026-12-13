package com.example.highschool_management.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.math.BigDecimal;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;

public record TiepNhanHocSinhRequest(
        @NotBlank(message = "Vui lòng nhập mã học sinh")
        @Size(max = 255, message = "Mã học sinh tối đa 255 ký tự")
        String maNghiepVu,

        @NotBlank(message = "Vui lòng nhập họ tên")
        String hoTen,

        @NotNull(message = "Vui lòng nhập ngày sinh")
        LocalDate ngaySinh,

        String thamChieuHoSoNguon,

        @PositiveOrZero(message = "Điểm tuyển sinh không được âm")
        @Digits(integer = 3, fraction = 2, message = "Điểm tối đa 3 chữ số nguyên và 2 chữ số thập phân")
        BigDecimal diemTuyenSinh
) {}
