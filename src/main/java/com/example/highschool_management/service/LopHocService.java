package com.example.highschool_management.service;

import com.example.highschool_management.dto.request.TaoLopHocRequest;
import com.example.highschool_management.dto.response.KetQuaTao;
import com.example.highschool_management.dto.response.LopHocResponse;
import com.example.highschool_management.dto.response.TrangKetQua;

public interface LopHocService {

    TrangKetQua<LopHocResponse> layTheoNam(
            int maNamHoc, Integer khoi, String tuKhoa, int page, int size
    );

    KetQuaTao tao(int maNamHoc, TaoLopHocRequest request);

    void suaSiSo(int maNamHoc, int maLop, int siSo, int version);
}
