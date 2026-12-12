package com.example.highschool_management.service;

import com.example.highschool_management.dto.request.PhanCongChuNhiemRequest;
import com.example.highschool_management.dto.request.PhanCongGiangDayRequest;
import com.example.highschool_management.dto.response.KetQuaPhanCong;
import com.example.highschool_management.dto.response.PhanCongResponse;

public interface PhanCongService {

    PhanCongResponse layPhanCong(
            long classId,
            long termId
    );

    KetQuaPhanCong phanCongChuNhiem(
            long classId,
            PhanCongChuNhiemRequest request,
            String tenDangNhap
    );

    KetQuaPhanCong phanCongGiangDay(
            long offeringId,
            PhanCongGiangDayRequest request,
            String tenDangNhap
    );
}