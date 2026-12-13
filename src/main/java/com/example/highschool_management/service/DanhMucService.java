package com.example.highschool_management.service;

import com.example.highschool_management.dto.response.CanBoResponse;
import com.example.highschool_management.dto.response.MonHocResponse;
import com.example.highschool_management.dto.response.TrangKetQua;

public interface DanhMucService {

    TrangKetQua<MonHocResponse> layMonHoc(String q, int page, int size);

    TrangKetQua<CanBoResponse> layCanBo(String q, int page, int size);
}