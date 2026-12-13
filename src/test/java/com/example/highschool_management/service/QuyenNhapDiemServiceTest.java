package com.example.highschool_management.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.highschool_management.dao.SoDiemDao;
import com.example.highschool_management.dao.TaiKhoanDao;
import com.example.highschool_management.enums.LoaiCotDiem;
import com.example.highschool_management.exception.AppException;
import com.example.highschool_management.exception.ErrorCode;
import com.example.highschool_management.model.TaiKhoan;
import com.example.highschool_management.service.impl.QuyenNhapDiemServiceImpl;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

class QuyenNhapDiemServiceTest {
    private final SoDiemDao dao = mock(SoDiemDao.class);
    private final TaiKhoanDao taiKhoanDao = mock(TaiKhoanDao.class);
    private final QuyenNhapDiemServiceImpl service = new QuyenNhapDiemServiceImpl(dao, taiKhoanDao);

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void teacherMayEnterOnlyTxWhenAssigned() {
        asAccount("teacher", "TEACHER", true);
        when(taiKhoanDao.findByTenDangNhap("teacher"))
                .thenReturn(Optional.of(account(7, "TEACHER", true)));
        when(dao.layPhamVi(9L)).thenReturn(Optional.of(scope()));
        when(dao.phanCongGiangDay(7, 9)).thenReturn(true);

        assertTrue(service.duocPhepNhapDiem(9L, LoaiCotDiem.TX));
        assertFalse(service.duocPhepNhapDiem(9L, LoaiCotDiem.GK));
    }

    @Test
    void officeMayEnterExamGradesButNotTx() {
        asAccount("office", "OFFICE", true);
        when(taiKhoanDao.findByTenDangNhap("office"))
                .thenReturn(Optional.of(account(3, "OFFICE", true)));
        when(dao.layPhamVi(9L)).thenReturn(Optional.of(scope()));

        assertTrue(service.duocPhepNhapDiem(9L, LoaiCotDiem.GK));
        assertTrue(service.duocPhepNhapDiem(9L, LoaiCotDiem.CK));
        assertFalse(service.duocPhepNhapDiem(9L, LoaiCotDiem.TX));
    }

    @Test
    void inactiveAccountIsRejected() {
        asAccount("teacher", "TEACHER", true);
        when(taiKhoanDao.findByTenDangNhap("teacher"))
                .thenReturn(Optional.of(account(7, "TEACHER", false)));
        when(dao.layPhamVi(9L)).thenReturn(Optional.of(scope()));

        AppException ex =
                assertThrows(
                        AppException.class, () -> service.kiemTraQuyenNhapDiem(9L, LoaiCotDiem.TX));
        assertEquals(ErrorCode.AUTHENTICATION_FAILED, ex.getErrorCode());
    }

    private void asAccount(String username, String role, boolean active) {
        var authentication =
                new UsernamePasswordAuthenticationToken(
                        username, "n/a", AuthorityUtils.createAuthorityList("ROLE_" + role));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private TaiKhoan account(int id, String role, boolean active) {
        return TaiKhoan.builder()
                .maDinhDanh(id)
                .maCanBo(id)
                .tenDangNhap(role.equals("OFFICE") ? "office" : "teacher")
                .vaiTro(role)
                .dangHoatDong(active)
                .build();
    }

    private SoDiemDao.PhamVi scope() {
        return new SoDiemDao.PhamVi(
                9,
                1,
                "Lop",
                2,
                1,
                3,
                "2026-2027",
                4,
                "Toan",
                "NUMBER",
                java.time.LocalDate.of(2026, 9, 1),
                java.time.LocalDate.of(2027, 1, 10));
    }
}
