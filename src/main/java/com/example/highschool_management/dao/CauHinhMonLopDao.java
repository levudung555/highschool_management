package com.example.highschool_management.dao;

import com.example.highschool_management.dto.response.CauHinhMonLopResponse;
import com.example.highschool_management.dto.response.CotMauResponse;

import java.util.List;
import java.util.Optional;

public interface CauHinhMonLopDao {
    record Lop(long namId, int version) {}
    record LopDangHoc(long lopId, long offeringId) {}

    Optional<Long> timNamCuaKy(long kyId, boolean khoa);

    Optional<Lop> timLop(long lopId, boolean khoa);

    boolean tonTaiMon(long monId);

    List<CotMauResponse> layMauCot(long kyId, long monId);

    CotMauResponse layHoacTaoCot(long kyId, long monId, String code, String kind);

    List<Long> xoaCotMau(long kyId, long monId, long cotId);

    List<LopDangHoc> layLopDangHoc(long kyId, long monId);

    List<CauHinhMonLopResponse.Mon> docCauHinh(long lopId, long kyId);

    long themMonVaoLop(long lopId, long kyId, long monId);

    int boSungCotConThieu(long offeringId);

    void goMonKhoiLop(long offeringId);

    void tangPhienBanLop(long lopId);
}
