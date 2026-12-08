package com.example.highschool_management.dao;


import com.example.highschool_management.model.TaiKhoan;

import java.util.Optional;

public interface TaiKhoanDao {
    boolean existsByTenDangNhap(String tenDangNhap);
    Optional<TaiKhoan> findByTenDangNhap(String tenDangNhap);
    TaiKhoan save(TaiKhoan taiKhoan);
}
