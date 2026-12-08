package com.example.highschool_management.dto.response;

import com.example.highschool_management.enums.EnumType;

public record TaiKhoanResponse
        (
                String tenCanBo,
                String tenDangNhap,
                EnumType vaiTro
        )
{
}
