package com.example.highschool_management.service;

import com.example.highschool_management.enums.LoaiCotDiem;
import com.example.highschool_management.model.TaiKhoan;

public interface QuyenNhapDiemService {
    void kiemTraQuyenXemSoDiem(Long maMonLopHocKy);

    void kiemTraQuyenNhapDiem(Long maMonLopHocKy, LoaiCotDiem loaiCotDiem);

    boolean duocPhepNhapDiem(Long maMonLopHocKy, LoaiCotDiem loaiCotDiem);

    TaiKhoan taiKhoanHienTai();
}
