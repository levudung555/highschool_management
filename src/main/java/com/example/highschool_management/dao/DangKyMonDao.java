package com.example.highschool_management.dao;

import com.example.highschool_management.dto.response.HoSoHocSinhResponse.DangKy;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface DangKyMonDao {
    record HocKy(long hoSo, int soThuTu, String trangThai) {}

    Optional<HocKy> timHocKy(long hocSinh, long ky, boolean khoa);
    List<DangKy> danhSach(long hoSo, long ky);
    Set<Long> monDuocHoc(long hoSo, long ky);
    void them(long hoSo, long ky, long mon, String trangThai, String canCu);
    int sua(long hoSo, long ky, long mon, String trangThai, String canCu, int version);
    void yeuCauDoiChieu(long hoSo, long ky, long mon);
    int kyDauTienBiAnhHuong(int nam, java.time.LocalDate ngay);
}
