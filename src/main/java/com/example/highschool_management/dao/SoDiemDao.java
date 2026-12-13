package com.example.highschool_management.dao;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface SoDiemDao {
    Optional<PhamVi> layPhamVi(long maMonLopHocKy);

    List<PhamVi> layPhanCong(long maHocKy, Long maLop, Long maMonHoc, Long maCanBo, boolean office);

    List<Cot> layCotDiem(long maMonLopHocKy);

    List<Dot> layDotNhapDiem(long maHocKy);

    boolean dotThuocHocKy(long maDot, long maHocKy);

    List<Long> layCotMoTrongDot(long maDot);

    Map<Long, List<Long>> layCotMoTrongCacDot(List<Long> maDot);

    List<HocSinhDong> layHocSinh(
            long maLop, long maNamHoc, long maHocKy, long maMonHoc, LocalDate ngay);

    Map<KhoaDiem, Diem> layDiem(List<Long> maHoSo, List<Long> maCot);

    Optional<Diem> layDiem(long maHoSo, long maCot);

    void taoDiem(Diem diem);

    Optional<Diem> timDiem(Long maDinhDanh);

    boolean capNhatDiem(Diem diem, int phienBan);

    boolean phanCongGiangDay(long maCanBo, long maMonLopHocKy);

    boolean phanCongChuNhiem(long maCanBo, long maLop, long maHocKy);

    boolean hoSoThuocLop(long maHoSo, long maNamHoc, long maLop, LocalDate ngay);

    boolean dangKyMonActive(long maHoSo, long maHocKy, long maMonHoc);

    Optional<String> trangThaiDangKyMon(long maHoSo, long maHocKy, long maMonHoc);

    boolean ketChuyenDaApDung(long maHoSo);

    void danhDauTongHopStale(long maHoSo, long maLop, String giaiDoan);

    record PhamVi(
            long maMonLopHocKy,
            long maLop,
            String tenLop,
            long maHocKy,
            int soThuTuHocKy,
            long maNamHoc,
            String namHoc,
            long maMonHoc,
            String tenMonHoc,
            String hinhThucDanhGia,
            LocalDate ngayBatDauHocKy,
            LocalDate ngayKetThucHocKy) {}

    record Cot(
            long maCotDiem,
            long maCotDiemApDungChoLop,
            String maNghiepVu,
            String loai,
            boolean dangKhoa) {}

    record Dot(
            long maDinhDanh,
            String ten,
            LocalDate ngayBatDau,
            LocalDate ngayKetThuc,
            boolean dangKhoa,
            boolean choPhepNhapSauHan) {}

    record HocSinhDong(
            long maHoSo,
            long maHocSinh,
            String maNghiepVuHocSinh,
            String hoTen,
            String trangThaiHocMon,
            String canCu) {}

    record KhoaDiem(long maHoSo, long maCot) {}

    record Diem(
            Long maDinhDanh,
            long maHoSo,
            long maCot,
            long maMonLopHocKy,
            long maDotNhapDiem,
            Integer diemSoNhan10,
            String ketQua,
            String ghiChu,
            int phienBan) {}
}
