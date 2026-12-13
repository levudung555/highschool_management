package com.example.highschool_management.service;

import com.example.highschool_management.dto.request.HuyKetChuyenRequest;
import com.example.highschool_management.dto.request.KetChuyenRequest;
import com.example.highschool_management.dto.response.KetChuyenResponse;
import com.example.highschool_management.dto.response.KetChuyenResponse.*;
import java.util.List;

public interface KetChuyenService {
    List<HocSinh> danhSach(long sourceClassId, String user);
    KetChuyenResponse xemTruoc(KetChuyenRequest request, String user);
    KetQua xacNhan(KetChuyenRequest request, String key, String user);
    DaHuy huy(long id, HuyKetChuyenRequest request, String user);
}
