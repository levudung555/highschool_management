package com.example.highschool_management.dao;

import com.example.highschool_management.dto.response.HocSinhChuaPhanLopResponse;
import com.example.highschool_management.dto.response.HocSinhTraCuuResponse;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface TiepNhanHocSinhDao {

    record HoSoNam(
            long maHoSoTheoNam,
            String nguonTiepNhan,
            String thamChieuHoSoNguon,
            BigDecimal diemTuyenSinh
    ) {}

    Optional<Long> timMaTaiKhoanGiaoVu(String tenDangNhap);

    boolean tonTaiNamHoc(long maNamHoc);

    List<HocSinhTraCuuResponse> layDanhSachNguon(
            long maNamHoc, String tuKhoa, int limit, long offset
    );

    Optional<HocSinhTraCuuResponse> khoaHocSinhTheoId(long maHocSinh);

    HocSinhTraCuuResponse layHoacTaoHocSinh(
            String maNghiepVu, String hoTen, LocalDate ngaySinh
    );

    Optional<HoSoNam> timHoSoNamDeTiepNhan(long maHocSinh, long maNamHoc);

    long themHoSoNam(
            long maHocSinh, long maNamHoc, String thamChieuHoSoNguon, BigDecimal diem
    );

    void ghiNhatKyTiepNhan(
            long maTaiKhoan, long maHoSoTheoNam, long maHocSinh, long maNamHoc
    );

    List<HocSinhChuaPhanLopResponse> layDanhSachChuaPhanLop(long maNamHoc);
}
