package com.example.highschool_management.dao;

import com.example.highschool_management.dto.response.PhieuDiemDanhResponse.Dong;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DiemDanhDao {
    record HocKy(long id, int thuTu) {}
    record Buoi(long id, boolean tinhChuyenCan, LocalDate ngayMoKhoa, int phienBan) {}
    record KhoangNamHoc(LocalDate ngayBatDau, LocalDate ngayKetThuc) {}
    record BuoiKeHoach(long lopId, LocalDate ngay, String buoiHoc, boolean tinhChuyenCan) {}

    Optional<KhoangNamHoc> khoangNamHoc(long namHocId);
    List<Long> lopTheoNamHoc(long namHocId);
    List<BuoiKeHoach> layKeHoach(long namHocId);
    void taoCacBuoi(List<BuoiKeHoach> cacBuoi);
    Optional<HocKy> timHocKy(long lop, LocalDate ngay, boolean khoa);
    Optional<Long> timGiaoVienChuNhiem(String user, long lop, long ky, boolean khoa);
    Optional<Buoi> timBuoi(long lop, LocalDate ngay, String buoi, boolean khoa);
    int capNhatKhoa(long maBuoi, LocalDate ngayMoKhoa, int phienBan);
    List<Dong> docPhieu(long lop, LocalDate ngay, long maBuoi);
    void them(long maBuoi, long hoSo, String trangThai);
    int sua(long maBuoi, long hoSo, String trangThai, int phienBan);
}
