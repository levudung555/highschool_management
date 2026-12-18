package com.example.highschool_management.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.highschool_management.dao.*;
import com.example.highschool_management.dto.request.*;
import com.example.highschool_management.dto.response.*;
import com.example.highschool_management.dto.response.HoSoHocSinhResponse.HocSinh;
import com.example.highschool_management.dto.response.HoSoHocSinhResponse.QuaTrinh;
import com.example.highschool_management.exception.*;
import com.example.highschool_management.service.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.json.JsonMapper;

class HoSoVaDiemDanhTest {
    private final HoSoHocSinhDao dao = mock(HoSoHocSinhDao.class);
    private final PhanLopDao lop = mock(PhanLopDao.class);
    private final HocKyDao ky = mock(HocKyDao.class);
    private final DangKyMonDao mon = mock(DangKyMonDao.class);
    private final DiemDanhDao diemDanh = mock(DiemDanhDao.class);
    private final NamHocWriteGuard guard = mock(NamHocWriteGuard.class);
    private final JsonMapper json = JsonMapper.builder().build();
    private final HoSoHocSinhServiceImpl hoSo =
            new HoSoHocSinhServiceImpl(
                    dao, mon, lop, new XuLyChuyenLop(dao, lop, mon, ky, json), json, guard);
    private final PhanLopServiceImpl phanLop = new PhanLopServiceImpl(lop, ky, json, guard);
    private final LocalDate dauNam = LocalDate.of(2026, 9, 5);
    private final LocalDate cuoiNam = LocalDate.of(2027, 6, 30);
    private final LocalDate ngayChuyen = LocalDate.of(2026, 10, 15);
    private final LocalDate ngaySinh = LocalDate.of(2011, 5, 1);
    private final PhanLopDao.Lop lopCu = new PhanLopDao.Lop(91, 10, "10A1", 10, 40);

    @BeforeEach
    void namHoc() {
        when(lop.giaoVu(eq("gv"), anyBoolean())).thenReturn(Optional.of(2L));
        when(ky.timKhoangNgayNamHoc(eq(10), anyBoolean()))
                .thenReturn(Optional.of(new HocKyDao.KhoangNgayNamHoc(dauNam, cuoiNam)));
    }

    @Test
    @DisplayName("TC13 – Xếp học sinh vào chỗ cuối của lớp 39 trên 40")
    void tc13XepChoCuoi() {
        ReflectionTestUtils.setField(phanLop, "khoaKy", "khoa-chi-dung-cho-test");
        var hs = new PhanLopDao.HoSo(11, 10, "HS01", "An", BigDecimal.valueOf(25), 1, true, false);
        when(lop.lop(eq(List.of(91L)), anyBoolean())).thenReturn(Map.of(91L, lopCu));
        when(lop.hoSo(eq(List.of(11L)), anyBoolean())).thenReturn(Map.of(11L, hs));
        when(lop.siSoCaoNhat(List.of(91L), dauNam, cuoiNam)).thenReturn(Map.of(91L, 39));
        when(lop.xepLop(eq(11L), eq(91L), eq(dauNam), anyString())).thenReturn(20L);

        var req = new PhanLopRequest(10, dauNam, List.of(11L), 91L, null, null);
        var duKien = phanLop.xemTruoc(req, "gv");
        var xacNhan =
                new PhanLopRequest(
                        10, dauNam, req.studentYearIds(), 91L, null, duKien.previewToken());
        assertEquals(List.of(20L), phanLop.xacNhan(xacNhan, "TC13", "gv").membershipIds());
        verify(lop).xepLop(eq(11L), eq(91L), eq(dauNam), anyString());
    }

    @Test
    @DisplayName("TC14 – Sửa địa chỉ liên hệ và giữ nguyên mã học sinh")
    void tc14SuaHoSo() {
        var cu = new HocSinh(1, "HS01", "An", ngaySinh, "Hà Nội", 1);
        when(dao.hocSinh(1, true)).thenReturn(Optional.of(cu));
        when(dao.sua(any(), eq(1))).thenReturn(1);
        var moi = hoSo.sua(1, 10, new SuaHocSinhRequest(null, null, "Đà Nẵng", 1), "gv");

        assertEquals(new HocSinh(1, "HS01", "An", ngaySinh, "Đà Nẵng", 2), moi);
        verify(dao).sua(moi, 1);
    }

    @Test
    @DisplayName("TC15 – Chuyển HS01 từ 10A1 sang 10A2 đúng ngày hiệu lực")
    void tc15ChuyenLop() {
        var dich = new PhanLopDao.Lop(92, 10, "10A2", 10, 40);
        when(lop.lop(List.of(91L, 92L), true)).thenReturn(Map.of(91L, lopCu, 92L, dich));
        when(dao.hoSoNam(eq(11L), anyBoolean()))
                .thenReturn(Optional.of(new HoSoHocSinhDao.HoSoNam(1, 11, 10, "ACTIVE")));
        when(dao.khoaLichSu(11))
                .thenReturn(List.of(new QuaTrinh(20, 91, "10A1", 10, dauNam, null, "Đầu cấp", 1)));
        when(dao.dongLop(20, ngayChuyen, 1)).thenReturn(1);
        when(lop.xepLop(11, 92, ngayChuyen, "Theo đơn")).thenReturn(21L);

        var req = new ChuyenLopRequest(11L, 91L, 92L, ngayChuyen, "Theo đơn", 1);
        var kq = hoSo.chuyen(req, "TC15", "gv");

        var thuTu = inOrder(dao, lop);
        thuTu.verify(dao).dongLop(20, ngayChuyen, 1);
        thuTu.verify(lop).xepLop(11, 92, ngayChuyen, "Theo đơn");
        assertEquals("10A1", kq.previous().className());
        assertEquals(ngayChuyen, kq.previous().ends());
        assertEquals("10A2", kq.current().className());
        assertEquals(ngayChuyen, kq.current().starts());
        assertNull(kq.current().ends());
    }

    @Test
    @DisplayName("TC16 – Tra cứu lớp cũ trước và tại ngày chuyển")
    void tc16TraCuuLichSu() {
        var truoc = ngayChuyen.minusDays(1);
        var hs =
                new PhanLopResponse.ThanhVien(
                        20, 11, "HS01", "An", ngaySinh, "INTAKE", null, dauNam, ngayChuyen);
        when(lop.lop(List.of(91L), false)).thenReturn(Map.of(91L, lopCu));
        when(lop.danhSachLop(91, truoc)).thenReturn(List.of(hs));
        when(lop.danhSachLop(91, ngayChuyen)).thenReturn(List.of());

        assertEquals(List.of(hs), phanLop.danhSachLop(91, truoc, "gv"));
        assertTrue(phanLop.danhSachLop(91, ngayChuyen, "gv").isEmpty());
        verify(lop).danhSachLop(91, truoc);
        verify(lop).danhSachLop(91, ngayChuyen);
    }

    private DiemDanhServiceImpl buoiSang(LocalDate homNay) {
        var zone = ZoneId.of("Asia/Ho_Chi_Minh");
        var clock = Clock.fixed(homNay.atTime(9, 0).atZone(zone).toInstant(), zone);
        when(diemDanh.timHocKy(92, ngayChuyen, true))
                .thenReturn(Optional.of(new DiemDanhDao.HocKy(19, 1)));
        when(diemDanh.timGiaoVienChuNhiem("lan", 92, 19, true)).thenReturn(Optional.of(7L));
        when(diemDanh.timBuoi(92, ngayChuyen, "AM", true))
                .thenReturn(Optional.of(new DiemDanhDao.Buoi(9, true, null, 1)));
        return new DiemDanhServiceImpl(diemDanh, dao, lop, json, clock, guard);
    }

    @Test
    @DisplayName("TC17 – Ghi nghỉ có phép")
    void tc17GhiVang() {
        var service = buoiSang(ngayChuyen);
        var cu = new PhieuDiemDanhResponse.Dong(11, "HS01", "An", null, 0);
        var moi = new PhieuDiemDanhResponse.Dong(11, "HS01", "An", "P", 1);
        when(diemDanh.docPhieu(92, ngayChuyen, 9)).thenReturn(List.of(cu)).thenReturn(List.of(moi));
        var req =
                new DiemDanhRequest(
                        92L, ngayChuyen, "AM", List.of(new DiemDanhRequest.Dong(11L, "P", 0)));

        assertEquals(moi, service.luu(req, "lan").items().getFirst());
        verify(diemDanh).them(9, 11, "P");
        verify(dao).danhDauTongHopCu(11, 1, false);
    }

    @Test
    @DisplayName("TC18 – Từ chối sửa buổi đã khóa")
    void tc18BuoiBiKhoa() {
        var service = buoiSang(ngayChuyen.plusDays(1));
        var req =
                new DiemDanhRequest(
                        92L, ngayChuyen, "AM", List.of(new DiemDanhRequest.Dong(11L, "P", 1)));

        var loi = assertThrows(LoiNamHoc.class, () -> service.luu(req, "lan"));
        assertEquals("ATTENDANCE_LOCKED", loi.getCode());
        verify(diemDanh, never()).sua(anyLong(), anyLong(), any(), anyInt());
        verify(diemDanh, never()).them(anyLong(), anyLong(), any());
    }
}
