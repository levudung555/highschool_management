package com.example.highschool_management.dao;

import java.time.Instant;

public interface NhatKyThayDoiDao {
    void ghi(
            long taiKhoanId,
            Instant thoiDiemUtc,
            String loaiDoiTuong,
            String idDoiTuong,
            String thaoTac,
            String noiDungJson);

    void ghiTaiKhoanTheoTenDangNhap(
            String tenDangNhap,
            Instant thoiDiemUtc,
            String loaiDoiTuong,
            String idDoiTuong,
            String thaoTac,
            String noiDungJson);
}
