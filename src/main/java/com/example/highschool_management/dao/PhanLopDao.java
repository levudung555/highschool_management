package com.example.highschool_management.dao;

import com.example.highschool_management.dto.response.PhanLopResponse.ThanhVien;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface PhanLopDao {
    record HoSo(long id, long nam, String ma, String ten, BigDecimal diem, int phienBan,
                boolean daTiepNhan, boolean daXepLop) {}
    record Lop(long id, long nam, String ten, int khoi, int sucChua) {}
    record Mon(long lop, long ky, long mon) {}
    record YeuCauCu(String maBam, String phanHoi) {}

    Optional<Long> giaoVu(String tenDangNhap, boolean khoa);
    Map<Long, HoSo> hoSo(List<Long> ids, boolean khoa);
    Map<Long, Lop> lop(List<Long> ids, boolean khoa);
    Map<Long, Integer> siSoCaoNhat(List<Long> ids, LocalDate tuNgay, LocalDate cuoiNam);
    List<Mon> monHoc(List<Long> ids, LocalDate tuNgay);
    void capNhatDiem(long hoSo, BigDecimal diem);
    long xepLop(long hoSo, long lop, LocalDate ngay, String lyDo);
    void dangKyMon(long hoSo, List<Mon> danhSach);
    void ghiNhatKy(long actor, String loai, long id, String thaoTac, String json);
    Optional<YeuCauCu> ketQuaCu(long actor, String route, String key);
    void luuKetQua(long actor, String route, String key, String maBam, String json);
    List<ThanhVien> danhSachLop(long lop, LocalDate ngay);
}
