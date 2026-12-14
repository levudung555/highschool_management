package com.example.highschool_management.service;

import com.example.highschool_management.dao.HoSoHocSinhDao.BoLoc;
import com.example.highschool_management.dto.request.*;
import com.example.highschool_management.dto.response.HoSoHocSinhResponse;
import com.example.highschool_management.dto.response.HoSoHocSinhResponse.*;
import com.example.highschool_management.dto.response.TrangKetQua;
import java.util.List;

public interface HoSoHocSinhService {
    TrangKetQua<KetQuaTim> tim(BoLoc loc, int page, int size, String user);
    HoSoHocSinhResponse xem(long id, Long yearId, String user);
    HocSinh sua(long id, long yearId, SuaHocSinhRequest request, String user);
    ChuyenLop chuyen(ChuyenLopRequest request, String key, String user);
    List<DangKy> xemDangKy(long id, long termId, String user);
    List<DangKy> luuDangKy(long id, DangKyMonRequest request, String user);
}
