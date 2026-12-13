package com.example.highschool_management.dao;

import com.example.highschool_management.dto.response.PhanCongResponse;

import java.util.List;
import java.util.Optional;

public interface PhanCongDao {

    record MonLop(
            long classId,
            long termId,
            long yearId,
            long termYearId,
            int version
    ) {}

    Optional<Long> timMaTaiKhoanAdmin(String tenDangNhap);

    boolean tonTaiCanBo(long staffId);

    Optional<PhanCongResponse.ChuNhiem> layChuNhiem(
            long classId,
            long termId
    );

    void themChuNhiem(
            long classId,
            long termId,
            long staffId
    );

    int suaChuNhiem(
            long classId,
            long termId,
            long staffId,
            int version
    );

    List<PhanCongResponse.MonGiangDay> layDanhSachGiangDay(
            long classId,
            long termId
    );

    Optional<MonLop> khoaMonLop(long offeringId);

    List<Long> layMaGiaoVien(long offeringId);

    void themGiaoVien(long offeringId, long staffId);

    void goGiaoVien(long offeringId, long staffId);

    void tangPhienBanMonLop(long offeringId);

    void ghiNhatKy(
            long actorId,
            String loaiDoiTuong,
            String khoaDoiTuong,
            String thaoTac,
            String noiDung
    );
}