package com.example.highschool_management.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.highschool_management.dao.*;
import com.example.highschool_management.dto.request.*;
import com.example.highschool_management.dto.response.*;
import com.example.highschool_management.enums.TrangThaiDotNhapDiem;
import com.example.highschool_management.exception.*;
import com.example.highschool_management.mapper.DotNhapDiemMapper;
import com.example.highschool_management.mapper.SoDiemMapper;
import com.example.highschool_management.model.DotNhapDiem;
import com.example.highschool_management.model.TaiKhoan;
import com.example.highschool_management.service.*;
import com.example.highschool_management.validator.DotNhapDiemValidator;
import com.example.highschool_management.validator.SoDiemValidator;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import tools.jackson.databind.json.JsonMapper;

class SoDiemVaRenLuyenTest {
    private final DotNhapDiemDao dotDao = mock(DotNhapDiemDao.class);
    private final SoDiemDao dao = mock(SoDiemDao.class);
    private final TaiKhoanDao tk = mock(TaiKhoanDao.class);
    private final KhoaDuLieuService khoa = mock(KhoaDuLieuService.class);
    private final NhatKyThayDoiDao audit = mock(NhatKyThayDoiDao.class);
    private final NamHocWriteGuard guard = mock(NamHocWriteGuard.class);
    private final JsonMapper json = JsonMapper.builder().build();
    private final Clock clock =
            Clock.fixed(Instant.parse("2026-10-15T02:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));
    private final LocalDate ngay = LocalDate.now(clock);
    private final DotNhapDiemServiceImpl dot =
            new DotNhapDiemServiceImpl(
                    dotDao,
                    audit,
                    new DotNhapDiemMapper(),
                    new DotNhapDiemValidator(dotDao),
                    json,
                    clock,
                    guard);
    private final SoDiemServiceImpl so =
            new SoDiemServiceImpl(
                    dao,
                    new QuyenNhapDiemServiceImpl(dao, tk),
                    dot,
                    khoa,
                    audit,
                    new SoDiemMapper(),
                    new SoDiemValidator(),
                    json,
                    clock,
                    guard);

    private void dangNhap(String ten) {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(ten, "", List.of()));
    }

    @AfterEach
    void dangXuat() {
        SecurityContextHolder.clearContext();
    }

    private void giaoVienToan() {
        dangNhap("GV01");
        var gv =
                TaiKhoan.builder()
                        .maCanBo(7)
                        .tenDangNhap("GV01")
                        .vaiTro("TEACHER")
                        .dangHoatDong(true)
                        .build();
        when(tk.findByTenDangNhap("GV01")).thenReturn(Optional.of(gv));
        when(dao.phanCongGiangDay(7, 15)).thenReturn(true);
        when(dao.layPhamVi(15))
                .thenReturn(
                        Optional.of(
                                new SoDiemDao.PhamVi(
                                        15,
                                        91,
                                        "10A1",
                                        19,
                                        1,
                                        10,
                                        "2026-2027",
                                        1,
                                        "Toán",
                                        "NUMBER",
                                        LocalDate.of(2026, 9, 5),
                                        LocalDate.of(2027, 1, 15))));
        when(dao.layCotDiem(15))
                .thenReturn(List.of(new SoDiemDao.Cot(3, 33, "GK_MH01", "GK", false)));
        when(dao.layHocSinh(91, 10, 19, 1, ngay))
                .thenReturn(
                        List.of(new SoDiemDao.HocSinhDong(11, 1, "HS01", "An", "ACTIVE", null)));
    }

    @Test
    @DisplayName("TC19 – Tạo đợt nhập điểm và liên kết cột thường xuyên TX1")
    void tc19TaoDot() {
        dangNhap("admin");
        var tx1 = new SoDiemDao.Cot(1, 31, "TX1_MH01_19", "TX", false);
        var cotDaChon = List.of(tx1.maCotDiem());
        when(dotDao.hocKyTonTai(19)).thenReturn(true);
        when(dotDao.layIdCotDiemTheoDanhSach(cotDaChon)).thenReturn(cotDaChon);
        when(dotDao.tao(any()))
                .thenAnswer(
                        call -> {
                            DotNhapDiem moi = call.getArgument(0);
                            moi.setMa_dinh_danh(5);
                            return moi;
                        });
        var req = new CreateDotNhapDiemRequest();
        req.setMaHocKy(19L);
        req.setTen("Điểm thường xuyên lần 1");
        req.setNgayBatDau(ngay);
        req.setNgayKetThuc(ngay.plusDays(3));
        req.setDanhSachCotDiem(cotDaChon);
        var moi = dot.taoDotNhapDiem(req);
        verify(dotDao).themCotDiem(5, cotDaChon);
        assertEquals(19L, moi.maHocKy());
        assertEquals("Điểm thường xuyên lần 1", moi.ten());
        assertEquals(cotDaChon, moi.danhSachCotDiem());
        assertEquals(TrangThaiDotNhapDiem.DANG_MO, moi.trangThai());

        giaoVienToan();
        var giuaKy = new SoDiemDao.Cot(3, 33, "GK_MH01_19", "GK", false);
        when(dao.layCotDiem(15)).thenReturn(List.of(tx1, giuaKy));
        when(dao.layDotNhapDiem(19))
                .thenReturn(
                        List.of(
                                new SoDiemDao.Dot(
                                        moi.maDinhDanh(),
                                        moi.ten(),
                                        moi.ngayBatDau(),
                                        moi.ngayKetThuc(),
                                        moi.dangKhoa(),
                                        moi.choPhepNhapSauHan())));
        when(dao.layCotMoTrongCacDot(List.of(5L))).thenReturn(Map.of(5L, moi.danhSachCotDiem()));
        var loc = new LocDotNhapDiemPhuHopRequest();
        loc.setMaMonLopHocKy(15L);
        var ds = so.layDotNhapDiemPhuHop(loc);
        assertEquals(1, ds.size());
        assertEquals(5L, ds.getFirst().getMaDinhDanh());
        assertEquals(cotDaChon, ds.getFirst().getDanhSachCotDiemDuocNhap());
    }

    private LuuDiemRequest nhap(String giaTri, int phienBan) {
        giaoVienToan();
        var dangMo = new DotNhapDiem();
        dangMo.setMa_hoc_ky(19);
        dangMo.setNgay_bat_dau(ngay);
        dangMo.setNgay_ket_thuc(ngay.plusDays(3));
        when(dotDao.timTheoId(5, false)).thenReturn(Optional.of(dangMo));
        when(dotDao.layIdCotDiemTheoDanhSach(List.of(3L))).thenReturn(List.of(3L));
        when(dao.dotThuocHocKy(5, 19)).thenReturn(true);
        var o = new DiemHocSinhRequest();
        o.setMaHoSoHocSinhTheoNam(11L);
        o.setMaCotDiem(3L);
        o.setDiemSo(new BigDecimal(giaTri));
        o.setPhienBan(phienBan);
        var req = new LuuDiemRequest();
        req.setMaMonLopHocKy(15L);
        req.setMaDotNhapDiem(5L);
        req.setDanhSachDiem(List.of(o));
        return req;
    }

    private void kiemTraLuu(String giaTri, int nhan10) {
        var req = nhap(giaTri, 0);
        var duLieu = new ArrayList<SoDiemDao.Diem>();
        doAnswer(
                        call -> {
                            duLieu.add(call.getArgument(0));
                            return null;
                        })
                .when(dao)
                .taoDiem(any());
        when(dao.layDiem(11, 3)).thenAnswer(call -> duLieu.stream().findFirst());

        var kq = so.luuDiem(req);
        assertEquals(1, kq.getSoLuongTaoMoi());
        assertEquals(1, duLieu.size());
        assertEquals(nhan10, duLieu.getFirst().diemSoNhan10());
        assertEquals(new BigDecimal(giaTri), kq.getDanhSachDiem().getFirst().getDiemSo());
    }

    @Test
    @DisplayName("TC20 – Điểm 0 là một giá trị đã nhập")
    void tc20DiemThapNhat() {
        assertNull(new SoDiemMapper().toDiem(null, 11, 3, 15L, 5L, true, null).getDiemSo());
        kiemTraLuu("0.0", 0);
    }

    @Test
    @DisplayName("TC21 – Lưu điểm 10")
    void tc21DiemCaoNhat() {
        kiemTraLuu("10.0", 100);
    }

    @Test
    @DisplayName("TC22 – Từ chối điểm 10,5")
    void tc22VuotThangDiem() {
        var req = nhap("10.5", 0);
        var loi = assertThrows(AppException.class, () -> so.luuDiem(req));
        assertEquals(ErrorCode.DIEM_SO_KHONG_HOP_LE, loi.getErrorCode());
        verify(dao, never()).taoDiem(any());
        verify(dao, never()).capNhatDiem(any(), anyInt());
    }

    @Test
    @DisplayName("TC23 – Từ chối sửa 8 thành 9 khi cột bị khóa")
    void tc23KhoaCot() {
        var req = nhap("9", 1);
        var cu = new SoDiemDao.Diem(1L, 11, 3, 15, 5, 80, null, null, 1);
        when(dao.layDiem(List.of(11L), List.of(3L)))
                .thenReturn(Map.of(new SoDiemDao.KhoaDiem(11, 3), cu));
        when(khoa.trangThaiKhoaCotDiem(List.of(33L))).thenReturn(Map.of(33L, true));
        var loi = assertThrows(AppException.class, () -> so.luuDiem(req));
        assertEquals(ErrorCode.COT_DIEM_DA_KHOA, loi.getErrorCode());
        verify(dao, never()).capNhatDiem(any(), anyInt());
        verify(dao, never()).taoDiem(any());
    }

    @Test
    @DisplayName("TC24 – Ghi mức rèn luyện Tốt và nhận xét")
    void tc24GhiRenLuyen() {
        var rl = mock(RenLuyenDao.class);
        var gv = mock(DiemDanhDao.class);
        var hs = mock(HoSoHocSinhDao.class);
        var service =
                new RenLuyenService(
                        rl,
                        gv,
                        hs,
                        mock(PhanLopDao.class),
                        json,
                        guard,
                        new TinhKetQuaMonHocCalculator());
        var ky = new RenLuyenService.Ky(19, 1, ngay, ngay.plusMonths(2), "10A1", "2026-2027");
        when(gv.timGiaoVienChuNhiem(eq("lan"), eq(91L), eq(19L), anyBoolean()))
                .thenReturn(Optional.of(7L));
        when(rl.ky(eq(91L), eq(19L), anyBoolean())).thenReturn(ky);
        when(rl.khoa(eq(91L), eq(19L), anyBoolean()))
                .thenReturn(new RenLuyenService.Khoa(false, false));
        var cu = new RenLuyenService.Dong(11, "HS01", "An", null, null, 0, 1, List.of());
        var moi = new RenLuyenService.Dong(11, "HS01", "An", "T", "Chăm học", 1, 1, List.of());
        when(rl.danhSach(91, ky)).thenReturn(List.of(cu)).thenReturn(List.of(moi));
        var sua = new RenLuyenService.Sua(11, "T", "Chăm học", 0);
        var kq = service.luu(new RenLuyenService.YeuCau(91, 19, List.of(sua)), "lan");
        verify(rl).ghi(11, 19, "T", "Chăm học", 0);
        verify(hs).danhDauTongHopCu(11, 1, false);
        assertEquals(moi, kq.items().getFirst());
    }
}
