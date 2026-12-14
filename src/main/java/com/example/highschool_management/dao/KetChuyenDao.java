package com.example.highschool_management.dao;

import com.example.highschool_management.dao.PhanLopDao.Mon;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface KetChuyenDao {
    record Nam(long id, LocalDate batDau, LocalDate ketThuc, LocalDate dauKyMot, LocalDate cuoiKyMot) {}

    record Nguon(long hoSo, long hocSinh, String ma, String ten, String trangThai,
                 Long tongHop, Integer phienBanTongHop, String trangThaiTongHop, String quyetDinh, Long daCoHoSoDich,
                 Long ketChuyen, Integer phienBanKetChuyen, Long lopDich, boolean canDoiChieu) {}

    record SuKien(long id, long hoSoNguon, Long hoSoDich, long lopDich, long tongHop,
                  String maHocSinh, String trangThai, int phienBan) {}

    record KetChuyenLichSu(long hoSo, String ma, String ten, Long tongHop,
                           String trangThaiTongHop, String quyetDinh, Long ketChuyen,
                           Integer phienBanKetChuyen, Long lopDich, boolean canDoiChieu) {}

    Optional<Nam> namHoc(long id, boolean khoa);
    Optional<Nam> namKeTiep(LocalDate cuoiNam, boolean khoa);
    List<Nguon> danhSachNguon(long lop, Nam nam, Long namDich, boolean khoa);
    List<KetChuyenLichSu> danhSachKetChuyenDaApDung(long lop, Nam nam);
    long taoHoSo(long hocSinh, long namDich, long hoSoNguon);
    long taoSuKien(long nguon, long dich, long tongHop, long lopDich);
    void dangKyMon(long hoSo, long ketChuyen, List<Mon> mon);
    Optional<SuKien> timSuKien(long id, boolean khoa);
    boolean hoSoConNguyen(SuKien suKien);
    Optional<String> lyDoChanHuy(long hoSo);
    void huy(SuKien suKien);
}
