package com.example.highschool_management.dao;

import com.example.highschool_management.dto.response.CanBoResponse;
import com.example.highschool_management.dto.response.MonHocResponse;

import java.util.List;

public interface DanhMucDao {

    List<MonHocResponse> layMonHoc(String tuKhoa, int size, long offset);

    long demMonHoc(String tuKhoa);

    List<CanBoResponse> layCanBo(String tuKhoa, int size, long offset);

    long demCanBo(String tuKhoa);
}