package com.example.highschool_management.service;

import com.example.highschool_management.dto.request.TaoHocKyRequest;
import com.example.highschool_management.dto.response.HocKyResponse;
import com.example.highschool_management.dto.response.KetQuaTao;
import com.example.highschool_management.dto.response.TrangKetQua;

public interface HocKyService {

    TrangKetQua<HocKyResponse> layTheoNam(int maNamHoc, int page, int size);

    KetQuaTao tao(int maNamHoc, TaoHocKyRequest request);
}