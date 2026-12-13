package com.example.highschool_management.dao;

import com.example.highschool_management.enums.LoaiCotDiem;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface KhoaDuLieuDao {
    boolean lopTonTai(long maLop);

    boolean hocKyTonTai(long maHocKy);

    boolean lopVaHocKyCungNamHoc(long maLop, long maHocKy);

    Optional<ThongTinLopHocKy> layThongTinLopHocKy(long maLop, long maHocKy);

    List<CotDiemKhoaData> layCotDiemTrongLopVaHocKy(long maLop, long maHocKy);

    int demCotDiemApDungTonTai(List<Long> maCotDiemApDungChoLop);

    List<CotDiemKhoaData> layCotDiemKhoaTheoPhamVi(
            long maLop, long maHocKy, List<Long> maCotDiemApDungChoLop);

    Map<Long, TrangThaiKhoaCotDiemData> layTrangThaiKhoaCotDiem(List<Long> maCotDiemApDungChoLop);

    void taoKhoaCotDiem(long maCotDiemApDungChoLop, boolean dangKhoa);

    boolean capNhatKhoaCotDiem(long maCotDiemApDungChoLop, int phienBan, boolean dangKhoa);

    Optional<TrangThaiKhoaRenLuyenData> layTrangThaiKhoaRenLuyen(long maLop, long maHocKy);

    void taoKhoaRenLuyen(long maLop, long maHocKy, boolean khoaNhanXet, boolean khoaMucRenLuyen);

    boolean capNhatKhoaRenLuyen(
            long maLop, long maHocKy, int phienBan, boolean khoaNhanXet, boolean khoaMucRenLuyen);

    record ThongTinLopHocKy(
            Long maNamHoc,
            String maNghiepVuNamHoc,
            Long maHocKy,
            Integer soThuTuHocKy,
            Long maLop,
            String tenLop) {}

    record CotDiemKhoaData(
            Long maMonHoc,
            String tenMonHoc,
            Long maCotDiemApDungChoLop,
            Long maCotDiem,
            String maNghiepVu,
            LoaiCotDiem loai,
            Boolean dangKhoa,
            Integer phienBan) {}

    record TrangThaiKhoaCotDiemData(Boolean dangKhoa, Integer phienBan) {}

    record TrangThaiKhoaRenLuyenData(
            Boolean khoaNhanXet, Boolean khoaMucRenLuyen, Integer phienBan) {}
}
