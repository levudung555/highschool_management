package com.example.highschool_management.dao;

import com.example.highschool_management.model.HocKy;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface HocKyDao {

    record KhoangNgayNamHoc(LocalDate batDau, LocalDate ketThuc) {}

    Optional<KhoangNgayNamHoc> timKhoangNgayNamHoc(int maNamHoc, boolean khoaDeGhi);

    List<HocKy> layTheoNam(int maNamHoc);

    int them(HocKy hocKy);
}