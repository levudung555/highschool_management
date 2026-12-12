package com.example.highschool_management.dto.response;

public record KetQuaLuuCotMau(
        long slotId,
        String code,
        String kind,
        int soLopDaCapNhat
) {}