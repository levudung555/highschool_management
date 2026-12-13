package com.example.highschool_management.dao;

import com.example.highschool_management.dto.response.HoSoHocSinhResponse.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface HoSoHocSinhDao {
    record BoLoc(String q, Long yearId, Integer grade, Long classId, LocalDate asOf) {}
    record HoSoNam(long studentId, long studentYearId, int yearId, String status) {}
    record DiemDanh(long id, LocalDate ngay, String buoi) {}

    List<KetQuaTim> tim(BoLoc loc, int limit, long offset);
    long dem(BoLoc loc);
    Optional<HocSinh> hocSinh(long id, boolean khoa);
    List<NamHoc> quaTrinh(long id, Long yearId);
    int sua(HocSinh hs, int phienBanCu);
    Optional<HoSoNam> hoSoNam(long id, boolean khoa);
    List<QuaTrinh> khoaLichSu(long hoSo);
    Optional<DiemDanh> timDiemDanhXungDot(long hoSo, long lopDich, LocalDate ngay);
    int dongLop(long id, LocalDate ngay, int version);
    void danhDauTongHopCu(long hoSo, int ky, boolean caKySau);
}
