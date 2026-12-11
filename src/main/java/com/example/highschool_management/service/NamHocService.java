package com.example.highschool_management.service;

import com.example.highschool_management.dto.request.TaoNamHocRequest;
import com.example.highschool_management.dto.response.KetQuaTao;
import com.example.highschool_management.dto.response.NamHocResponse;
import com.example.highschool_management.dto.response.TrangKetQua;

public interface NamHocService {

    TrangKetQua<NamHocResponse> layDanhSach(int page, int size);

    KetQuaTao tao(TaoNamHocRequest request);
}