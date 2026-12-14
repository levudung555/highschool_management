package com.example.highschool_management.dao;

import com.example.highschool_management.service.RenLuyenService.*;
import java.util.List;

public interface RenLuyenDao {
    Ky ky(long lop, long ky, boolean khoa);
    Khoa khoa(long lop, long ky, boolean ghi);
    List<Dong> danhSach(long lop, Ky ky);
    List<DiemCot> diemTheoMon(List<Long> hoSoNamIds, long lopId, long hocKyId);
    void ghi(long hoSo, long ky, String muc, String nhanXet, int version);
}
