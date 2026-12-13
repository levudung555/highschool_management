package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.DiemDanhDao;
import com.example.highschool_management.dao.HoSoHocSinhDao;
import com.example.highschool_management.dao.PhanLopDao;
import com.example.highschool_management.dto.request.DiemDanhRequest;
import com.example.highschool_management.dto.request.KhoaDiemDanhRequest;
import com.example.highschool_management.dto.response.PhieuDiemDanhResponse.Dong;
import com.example.highschool_management.exception.LoiNamHoc;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.*;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DiemDanhServiceTest {
    private final DiemDanhDao dao = mock(DiemDanhDao.class);
    private final HoSoHocSinhDao hoSo = mock(HoSoHocSinhDao.class);
    private final PhanLopDao lop = mock(PhanLopDao.class);
    private final DiemDanhServiceImpl service = taiThoiDiem("2026-10-16T16:59:59Z");

    private DiemDanhServiceImpl taiThoiDiem(String utc) {
        var dongHo = Clock.fixed(Instant.parse(utc), ZoneId.of("Asia/Ho_Chi_Minh"));
        return new DiemDanhServiceImpl(dao, hoSo, lop, JsonMapper.builder().build(), dongHo);
    }
    private final LocalDate ngay = LocalDate.of(2026, 10, 16);
    private final Dong binh = new Dong(10, "HS10", "Bình", null, 0);
    private final Dong an = new Dong(11, "HS11", "An", "K", 1);

    @BeforeEach
    void taoPhieu() {
        when(dao.timHocKy(eq(6L), eq(ngay), anyBoolean())).thenReturn(Optional.of(new DiemDanhDao.HocKy(5, 1)));
        when(dao.timGiaoVienChuNhiem(eq("lan"), eq(6L), eq(5L), anyBoolean())).thenReturn(Optional.of(8L));
        when(dao.timBuoi(eq(6L), eq(ngay), eq("AM"), anyBoolean()))
                .thenReturn(Optional.of(new DiemDanhDao.Buoi(9, true, null, 1)));
        when(dao.docPhieu(6, ngay, 9)).thenReturn(List.of(binh, an));
    }

    private DiemDanhRequest phieu(DiemDanhRequest.Dong... items) {
        return new DiemDanhRequest(6L, ngay, "AM", List.of(items));
    }

    @Test
    void quaNuaDemVietNamChiDuocXem() {
        assertFalse(service.xem(6, ngay, "AM", "lan").readOnly());
        var sau = taiThoiDiem("2026-10-16T17:00:00Z");
        assertTrue(sau.xem(6, ngay, "AM", "lan").readOnly());
        for (var dong : List.of(new DiemDanhRequest.Dong(10L, "P", 0), new DiemDanhRequest.Dong(11L, "P", 1))) {
            var loi = assertThrows(LoiNamHoc.class, () -> sau.luu(phieu(dong), "lan"));
            assertEquals("ATTENDANCE_LOCKED", loi.getCode());
        }
        verifyNoInteractions(hoSo, lop);
    }

    @Test
    void ngayTuongLaiKhongDuocGhiHayMoKhoa() {
        var truoc = taiThoiDiem("2026-10-15T16:59:59Z");
        var req = phieu(new DiemDanhRequest.Dong(10L, "P", 0));
        assertTrue(truoc.xem(6, ngay, "AM", "lan").readOnly());
        assertEquals("FUTURE_ATTENDANCE_DATE", assertThrows(LoiNamHoc.class, () -> truoc.luu(req, "lan")).getCode());
        when(lop.giaoVu("gv", true)).thenReturn(Optional.of(20L));
        var mo = new KhoaDiemDanhRequest(6L, ngay, "AM", false, 1, "Bổ sung");
        assertEquals("PAST_SESSION_REQUIRED",
                assertThrows(LoiNamHoc.class, () -> truoc.capNhatKhoa(mo, "gv")).getCode());
    }

    @Test
    void moKhoaChiCoHieuLucTrongNgayCap() {
        when(dao.timBuoi(eq(6L), eq(ngay), eq("AM"), anyBoolean()))
                .thenReturn(Optional.of(new DiemDanhDao.Buoi(9, true, ngay.plusDays(1), 2)));
        var mo = taiThoiDiem("2026-10-17T16:59:59Z");
        var req = phieu(new DiemDanhRequest.Dong(10L, "P", 0));
        assertFalse(mo.luu(req, "lan").readOnly());
        verify(dao).them(9, 10, "P");
        var hetHan = taiThoiDiem("2026-10-17T17:00:00Z");
        assertEquals("ATTENDANCE_LOCKED", assertThrows(LoiNamHoc.class, () -> hetHan.luu(req, "lan")).getCode());
    }

    @Test
    void giaoVuMoKhoaGhiLyDoVaTangPhienBanBuoi() {
        var sau = taiThoiDiem("2026-10-17T00:00:00Z");
        when(lop.giaoVu("gv", true)).thenReturn(Optional.of(20L));
        when(dao.capNhatKhoa(9, ngay.plusDays(1), 1)).thenReturn(1);
        var mo = new KhoaDiemDanhRequest(6L, ngay, "AM", false, 1, "Bổ sung");
        var kq = sau.capNhatKhoa(mo, "gv");
        assertFalse(kq.locked());
        assertEquals(2, kq.version());
        verify(lop).ghiNhatKy(eq(20L), eq("BUOI_DIEM_DANH"), eq(9L), eq("UNLOCK"), contains("Bổ sung"));
    }

    @Test
    void chuaGhiKhongCoNghiaLaNghi() {
        var ketQua = service.xem(6, ngay, "AM", "lan");
        assertNull(ketQua.items().getFirst().status());
        assertEquals(0, ketQua.items().getFirst().version());
        assertTrue(ketQua.countsForYear());
    }

    @Test
    void saiChuNhiemKhongDuocDocDanhSach() {
        var loi = assertThrows(LoiNamHoc.class, () -> service.xem(6, ngay, "AM", "hoa"));
        assertEquals(403, loi.getStatus().value());
        verify(dao, never()).docPhieu(anyLong(), any(), anyLong());
    }

    @Test
    void khongTuTaoBuoiNgoaiKeHoach() {
        var loi = assertThrows(LoiNamHoc.class, () -> service.xem(6, ngay, "PM", "lan"));
        assertEquals("SESSION_NOT_FOUND", loi.getCode());
    }

    @Test
    void hocSinhDaChuyenLopBiTuChoi() {
        var req = phieu(new DiemDanhRequest.Dong(12L, "P", 0));
        var loi = assertThrows(LoiNamHoc.class, () -> service.luu(req, "lan"));
        assertEquals("NOT_IN_CLASS", loi.getCode());
        verifyNoInteractions(hoSo, lop);
    }

    @Test
    void dongThuHaiCuKhongGhiDongDau() {
        var req = phieu(new DiemDanhRequest.Dong(10L, "P", 0), new DiemDanhRequest.Dong(11L, "PRESENT", 0));
        var loi = assertThrows(LoiNamHoc.class, () -> service.luu(req, "lan"));
        assertEquals("items[1].version", loi.getField());
        verify(dao, never()).them(anyLong(), anyLong(), anyString());
    }

    @Test
    void tuChoiTrungHoSo() {
        var dong = new DiemDanhRequest.Dong(10L, "K", 0);
        var loi = assertThrows(LoiNamHoc.class, () -> service.luu(phieu(dong, dong), "lan"));
        assertEquals("DUPLICATE_STUDENT", loi.getCode());
    }

    @Test
    void ghiMoiChiAnhHuongHocSinhThayDoi() {
        service.luu(phieu(new DiemDanhRequest.Dong(10L, "P", 0), new DiemDanhRequest.Dong(11L, "K", 1)), "lan");
        verify(dao).them(9, 10, "P");
        verify(dao, never()).sua(anyLong(), anyLong(), anyString(), anyInt());
        verify(hoSo).danhDauTongHopCu(10, 1, false);
        verifyNoMoreInteractions(hoSo);
        verify(lop).ghiNhatKy(eq(8L), eq("BUOI_DIEM_DANH"), eq(9L), eq("CREATE"), contains("\"after\":\"P\""));
    }

    @Test
    void suaDongDaBiGhiDeTrongLucLuu() {
        when(dao.sua(9, 11, "PRESENT", 1)).thenReturn(0);
        var req = phieu(new DiemDanhRequest.Dong(11L, "PRESENT", 1));
        var loi = assertThrows(LoiNamHoc.class, () -> service.luu(req, "lan"));
        assertEquals("STALE_VERSION", loi.getCode());
        verifyNoInteractions(hoSo, lop);
    }

    @Test
    void suaVaTraLaiPhienBanMoi() {
        when(dao.sua(9, 11, "PRESENT", 1)).thenReturn(1);
        var moi = new Dong(11, "HS11", "An", "PRESENT", 2);
        when(dao.docPhieu(6, ngay, 9)).thenReturn(List.of(an)).thenReturn(List.of(moi));
        var ketQua = service.luu(phieu(new DiemDanhRequest.Dong(11L, "PRESENT", 1)), "lan");
        assertEquals(moi, ketQua.items().getFirst());
        verify(lop).ghiNhatKy(eq(8L), eq("BUOI_DIEM_DANH"), eq(9L), eq("UPDATE"), contains("\"before\":\"K\""));
    }
}
