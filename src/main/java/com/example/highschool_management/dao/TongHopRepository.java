package com.example.highschool_management.dao;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface TongHopRepository {
    Optional<Map<String, Object>> layPhamVi(long maLop);

    List<Map<String, Object>> layHocSinh(long maLop, long maNamHoc, LocalDate ngayChot);

    List<Map<String, Object>> layMonVaDiem(
            List<Long> maHoSo, long hk1, long hk2, LocalDate ngayChot);

    List<Map<String, Object>> layRenLuyen(List<Long> maHoSo, long hk1, long hk2);

    List<Map<String, Object>> layChuyenCan(
            List<Long> maHoSo, long maNamHoc, LocalDate ngayBatDau, LocalDate ngayChot);

    List<Map<String, Object>> layDanhGiaLai(List<Long> maHoSo);

    boolean daKetChuyen(long maHoSo);

    Optional<Map<String, Object>> layHoSo(long maHoSo);

    Optional<Map<String, Object>> layMonTheoHoSoVaNam(long maHoSo, long maMon);

    Optional<String> laySnapshotYearMoiNhat(long maHoSo);

    void danhDauYearStale(long maHoSo);

    int lanTongHopKeTiep(long maHoSo, String giaiDoan);

    void khoaHoSo(long maHoSo);

    Optional<Map<String, Object>> timYeuCau(long maTaiKhoan, String path, String key);

    void khoaYeuCau(String tenDangNhap, String path, String key);

    long luuTongHop(
            long maHoSo,
            long maLop,
            String giaiDoan,
            int lan,
            String trangThai,
            String snapshot,
            String quyetDinh);

    void chuyenFinalThanhStale(long maHoSo, String giaiDoan);

    void ghiYeuCau(long maTaiKhoan, String path, String key, String hash, String response);

    long luuDanhGiaLai(
            long maHoSo, Long maMon, String loai, String giaTri, String canCu, long taiKhoan);
}
