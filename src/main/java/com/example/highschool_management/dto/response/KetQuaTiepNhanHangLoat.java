package com.example.highschool_management.dto.response;

import java.util.List;

public record KetQuaTiepNhanHangLoat(
        int tongSo, int tiepNhanMoi, int daTiepNhan, int thatBai, List<ChiTiet> chiTiet
) {
    public enum TrangThai { SUCCESS, ALREADY_EXISTS, ERROR }

    public record ChiTiet(
            int dong, Long maHocSinh, String maNghiepVu, TrangThai trangThai, String thongBao
    ) {}

    public static KetQuaTiepNhanHangLoat tongHop(List<ChiTiet> ketQua) {
        int moi = 0;
        int daCo = 0;
        int loi = 0;
        for (var dong : ketQua) {
            switch (dong.trangThai()) {
                case SUCCESS -> moi++;
                case ALREADY_EXISTS -> daCo++;
                case ERROR -> loi++;
            }
        }
        return new KetQuaTiepNhanHangLoat(ketQua.size(), moi, daCo, loi, List.copyOf(ketQua));
    }
}
