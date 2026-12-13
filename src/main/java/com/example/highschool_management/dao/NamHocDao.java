package com.example.highschool_management.dao;

import com.example.highschool_management.model.NamHoc;
import java.util.List;

public interface NamHocDao {
    List<NamHoc> layDanhSach(int kichThuocTrang, long viTriBatDau);
    long demTatCa();
    int them(NamHoc namHoc);
}