package com.example.highschool_management.dao;

import com.example.highschool_management.model.LopHoc;
import java.util.List;

public interface LopHocDao {

    List<LopHoc> layTheoNam(
            int maNamHoc, Integer khoi, String tuKhoa, int kichThuoc, long viTriBatDau
    );

    long demTheoNam(int maNamHoc, Integer khoi, String tuKhoa);

    int them(LopHoc lopHoc);

    int suaSiSo(int id, int siSo, int version);
}
