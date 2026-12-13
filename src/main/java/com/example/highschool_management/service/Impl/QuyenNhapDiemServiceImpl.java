package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.SoDiemDao;
import com.example.highschool_management.dao.TaiKhoanDao;
import com.example.highschool_management.enums.LoaiCotDiem;
import com.example.highschool_management.exception.AppException;
import com.example.highschool_management.exception.ErrorCode;
import com.example.highschool_management.model.TaiKhoan;
import com.example.highschool_management.service.QuyenNhapDiemService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class QuyenNhapDiemServiceImpl implements QuyenNhapDiemService {
    private final SoDiemDao dao;
    private final TaiKhoanDao taiKhoanDao;

    @Override
    public void kiemTraQuyenXemSoDiem(Long maMonLopHocKy) {
        SoDiemDao.PhamVi scope =
                dao.layPhamVi(maMonLopHocKy)
                        .orElseThrow(
                                () -> new AppException(ErrorCode.MON_LOP_HOC_KY_KHONG_TIM_THAY));
        TaiKhoan account = account();
        if (account.getVaiTro().equals("ADMIN") || account.getVaiTro().equals("OFFICE")) return;
        if (account.getVaiTro().equals("TEACHER")
                && (dao.phanCongGiangDay(account.getMaCanBo(), maMonLopHocKy)
                        || dao.phanCongChuNhiem(
                                account.getMaCanBo(), scope.maLop(), scope.maHocKy()))) return;
        throw new AppException(ErrorCode.KHONG_CO_QUYEN_XEM_SO_DIEM);
    }

    @Override
    public void kiemTraQuyenNhapDiem(Long maMonLopHocKy, LoaiCotDiem loai) {
        if (!duocPhepNhapDiem(maMonLopHocKy, loai)) {
            throw new AppException(ErrorCode.KHONG_CO_QUYEN_NHAP_DIEM);
        }
    }

    @Override
    public boolean duocPhepNhapDiem(Long maMonLopHocKy, LoaiCotDiem loai) {
        if (maMonLopHocKy == null || loai == null) return false;
        SoDiemDao.PhamVi scope = dao.layPhamVi(maMonLopHocKy).orElse(null);
        if (scope == null) return false;
        TaiKhoan account = account();
        if (account.getVaiTro().equals("TEACHER")) {
            return loai == LoaiCotDiem.TX
                    && dao.phanCongGiangDay(account.getMaCanBo(), maMonLopHocKy);
        }
        return account.getVaiTro().equals("OFFICE")
                && (loai == LoaiCotDiem.GK || loai == LoaiCotDiem.CK);
    }

    @Override
    public TaiKhoan taiKhoanHienTai() {
        return account();
    }

    private TaiKhoan account() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || authentication.getName() == null
                || authentication.getName().isBlank()
                || !authentication.isAuthenticated()) {
            throw new AppException(ErrorCode.AUTHENTICATION_FAILED);
        }
        TaiKhoan account =
                taiKhoanDao
                        .findByTenDangNhap(authentication.getName())
                        .orElseThrow(() -> new AppException(ErrorCode.AUTHENTICATION_FAILED));
        if (!Boolean.TRUE.equals(account.getDangHoatDong())) {
            throw new AppException(ErrorCode.AUTHENTICATION_FAILED);
        }
        if (!account.getVaiTro().equals("ADMIN")
                && !account.getVaiTro().equals("OFFICE")
                && !account.getVaiTro().equals("TEACHER")) {
            throw new AppException(ErrorCode.KHONG_CO_QUYEN_NHAP_DIEM);
        }
        return account;
    }
}
