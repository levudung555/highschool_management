package com.example.highschool_management.service;

import com.example.highschool_management.dto.request.TiepNhanHocSinhRequest;
import com.example.highschool_management.dto.response.HocSinhChuaPhanLopResponse;
import com.example.highschool_management.dto.response.HocSinhTraCuuResponse;
import com.example.highschool_management.dto.response.TiepNhanHocSinhResponse;

import java.util.List;

public interface TiepNhanHocSinhService {

    List<HocSinhTraCuuResponse> layDanhSachNguon(
            long maNamHoc, String tuKhoa, int page, int size, String tenDangNhap
    );

    TiepNhanHocSinhResponse tiepNhanTheoId(long maNamHoc, long maHocSinh, String tenDangNhap);

    TiepNhanHocSinhResponse tiepNhan(
            long maNamHoc, TiepNhanHocSinhRequest request, String tenDangNhap
    );

    List<HocSinhChuaPhanLopResponse> layDanhSachChuaPhanLop(
            long maNamHoc, String tenDangNhap
    );
}
