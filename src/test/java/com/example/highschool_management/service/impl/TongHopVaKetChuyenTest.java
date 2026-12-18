package com.example.highschool_management.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.highschool_management.dao.*;
import com.example.highschool_management.dto.request.*;
import com.example.highschool_management.dto.response.*;
import com.example.highschool_management.enums.GiaiDoanTongHop;
import com.example.highschool_management.enums.TrangThaiTongHop;
import com.example.highschool_management.exception.*;
import com.example.highschool_management.model.TaiKhoan;
import com.example.highschool_management.service.*;
import java.io.ByteArrayInputStream;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.*;
import java.util.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.json.JsonMapper;

class TongHopVaKetChuyenTest {
    private final JsonMapper json = JsonMapper.builder().build();
    private final NamHocWriteGuard guard = mock(NamHocWriteGuard.class);
    private final TongHopRepository repo = mock(TongHopRepository.class);
    private final TaiKhoanDao tk = mock(TaiKhoanDao.class);
    private final KetChuyenDao dao = mock(KetChuyenDao.class);
    private final PhanLopDao lop = mock(PhanLopDao.class);
    private final LocalDate dauNam = LocalDate.of(2026, 9, 5);
    private final LocalDate cuoiKy = LocalDate.of(2027, 1, 15);
    private final LocalDate dauNamMoi = LocalDate.of(2027, 9, 5);

    @AfterEach
    void dangXuat() {
        SecurityContextHolder.clearContext();
    }

    private TongHopServiceImpl hocKyMot(boolean thieuCkToan) {
        var tinhMon = new TinhKetQuaMonHocCalculator();
        var tinhHs =
                new TongHopStudentCalculator(
                        tinhMon,
                        new TongHopTermCalculator(tinhMon),
                        new XepMucHocTapCalculator(),
                        new XetKetQuaCuoiNamCalculator());
        var service =
                new TongHopServiceImpl(
                        repo,
                        tinhHs,
                        tk,
                        mock(NhatKyThayDoiDao.class),
                        new PreviewTokenSigner(json, "khoa-chi-dung-cho-test"),
                        json,
                        guard);
        when(repo.layPhamVi(91))
                .thenReturn(
                        Optional.of(
                                Map.of(
                                        "ma_lop",
                                        91L,
                                        "ten_lop",
                                        "10A1",
                                        "ma_nam_hoc",
                                        10L,
                                        "nam_hoc",
                                        "2026-2027",
                                        "nam_bat_dau",
                                        dauNam,
                                        "hk1",
                                        19L,
                                        "hk2",
                                        20L,
                                        "hk1_ket_thuc",
                                        cuoiKy)));
        when(repo.layHocSinh(91, 10, cuoiKy))
                .thenReturn(
                        List.of(
                                Map.of(
                                        "ma_ho_so",
                                        11L,
                                        "ma_hoc_sinh",
                                        1L,
                                        "ma_nghiep_vu",
                                        "HS01",
                                        "ho_ten",
                                        "An")));
        when(repo.layRenLuyen(List.of(11L), 19, 20))
                .thenReturn(
                        List.of(Map.of("ma_ho_so", 11L, "ma_hoc_ky", 19L, "muc_ren_luyen", "T")));
        when(repo.lanTongHopKeTiep(11, "HK1")).thenReturn(1, 2);

        var cacMon = List.of("Toán", "Văn", "Anh", "Lý", "Hóa", "Sinh");
        var bangDiem = new ArrayList<Map<String, Object>>();
        long maCot = 0;
        for (int i = 0; i < cacMon.size(); i++) {
            for (String loai : List.of("TX", "TX", "GK", "CK")) {
                var cot = new LinkedHashMap<String, Object>();
                cot.put("ma_ho_so", 11L);
                cot.put("ma_hoc_ky", 19L);
                cot.put("ma_mon_hoc", i + 1);
                cot.put("ten_mon", cacMon.get(i));
                cot.put("trang_thai", "ACTIVE");
                cot.put("hinh_thuc_danh_gia", "NUMBER");
                cot.put("ma_cot_diem", ++maCot);
                cot.put("loai", loai);
                boolean thieu = thieuCkToan && i == 0 && loai.equals("CK");
                cot.put("diem_so_nhan_10", thieu ? null : 80);
                bangDiem.add(cot);
            }
        }
        when(repo.layMonVaDiem(List.of(11L), 19, 20, cuoiKy)).thenReturn(bangDiem);
        return service;
    }

    private XemTruocTongHopRequest yeuCauHocKyMot() {
        var req = new XemTruocTongHopRequest();
        req.setMaLop(91L);
        req.setGiaiDoanTongHop(GiaiDoanTongHop.HK1);
        return req;
    }

    @Test
    @DisplayName("TC25 – Báo thiếu điểm cuối kỳ Toán và chặn chốt học kỳ")
    void tc25ThieuKetQua() {
        var kq = hocKyMot(true).xemTruoc(yeuCauHocKyMot());
        assertFalse(kq.duocChot());
        assertNull(kq.previewToken());
        assertEquals(1, kq.thieuDuLieu());
        var loi =
                kq.hocSinh().getFirst().loi().stream()
                        .filter(l -> "THIEU_DIEM_CK".equals(l.maLoi()))
                        .findFirst()
                        .orElseThrow();
        assertEquals(11L, loi.maHoSo());
        assertEquals(1L, loi.maMon());
        assertEquals(4L, loi.maCot());
        assertTrue(loi.noiDung().contains("Toán"));
        verify(repo, never())
                .luuTongHop(anyLong(), anyLong(), any(), anyInt(), eq("FINAL"), any(), any());
    }

    @Test
    @DisplayName("TC26 – Chốt học kỳ đủ điểm và rèn luyện")
    void tc26ChotHocKy() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("gv", "", List.of()));
        when(tk.findByTenDangNhap("gv"))
                .thenReturn(
                        Optional.of(
                                TaiKhoan.builder()
                                        .maDinhDanh(2)
                                        .vaiTro("OFFICE")
                                        .dangHoatDong(true)
                                        .build()));
        var service = hocKyMot(false);
        var xem = service.xemTruoc(yeuCauHocKyMot());
        assertTrue(xem.duocChot());
        assertNotNull(xem.previewToken());
        when(repo.luuTongHop(
                        eq(11L), eq(91L), eq("HK1"), eq(2), eq("FINAL"), anyString(), isNull()))
                .thenReturn(55L);
        var req = new ChotTongHopRequest();
        req.setMaLop(91L);
        req.setGiaiDoanTongHop(GiaiDoanTongHop.HK1);
        req.setPreviewToken(xem.previewToken());

        var kq = service.chot(req, "TC26");
        assertEquals(1, kq.soLuong());
        assertEquals(55L, kq.ketQua().getFirst().id());
        assertEquals(TrangThaiTongHop.FINAL, kq.ketQua().getFirst().trangThai());
        var banChot = ArgumentCaptor.forClass(String.class);
        verify(repo)
                .luuTongHop(
                        eq(11L),
                        eq(91L),
                        eq("HK1"),
                        eq(2),
                        eq("FINAL"),
                        banChot.capture(),
                        isNull());
        var data = json.readTree(banChot.getValue());
        assertEquals("HS01", data.path("ma_nghiep_vu_hoc_sinh").asString());
        assertEquals("T", data.path("muc_ren_luyen").asString());
        assertEquals(6, data.path("danh_sach_mon_hoc").size());
        assertEquals(8.0, data.at("/danh_sach_mon_hoc/0/diem_trung_binh_hk1").asDouble());
    }

    private ResultSet hocSinh(String ma, String ten, String diem) throws SQLException {
        var rs = mock(ResultSet.class);
        when(rs.getString("ma_nghiep_vu")).thenReturn(ma);
        when(rs.getString("ho_ten")).thenReturn(ten);
        if (diem != null) {
            when(rs.getObject("ma_dinh_danh", Long.class))
                    .thenReturn("HS01".equals(ma) ? 55L : 56L);
            when(rs.getInt("phien_ban")).thenReturn(1);
            when(rs.getString("du_lieu_tai_lan_tong_hop"))
                    .thenReturn(
                            """
                    {"danh_sach_mon_hoc":[{"ma_mon_hoc":1,"ten_mon_hoc":"Toán","diem_trung_binh_hk1":%s}],
                     "muc_hoc_tap":"K","muc_ren_luyen":"T","tong_so_buoi_nghi":1}
                    """
                                    .formatted(diem));
        }
        return rs;
    }

    private BaoCaoService baoCaoLop(boolean daChotHet) throws SQLException {
        var jdbc = mock(JdbcTemplate.class);
        var phamVi = mock(ResultSet.class);
        when(phamVi.getString(1)).thenReturn("10A1");
        when(phamVi.getString(2)).thenReturn("2026-2027");
        when(phamVi.getObject(3, LocalDate.class)).thenReturn(LocalDate.of(2027, 6, 30));
        when(phamVi.getObject(4, LocalDate.class)).thenReturn(cuoiKy);
        var an = hocSinh("HS01", "An", "8.5");
        var binh = hocSinh("HS02", "Bình", daChotHet ? "7.2" : null);
        when(jdbc.query(
                        contains("FROM lop_hoc"),
                        any(RowMapper.class),
                        eq("HK1"),
                        eq("HK1"),
                        eq(91L)))
                .thenAnswer(call -> List.of(call.<RowMapper<?>>getArgument(1).mapRow(phamVi, 0)));
        when(jdbc.query(
                        contains("FROM lich_su_xep_lop"),
                        any(RowMapper.class),
                        eq("HK1"),
                        eq(91L),
                        eq(cuoiKy),
                        eq(cuoiKy)))
                .thenAnswer(
                        call -> {
                            RowMapper<?> mapper = call.getArgument(1);
                            return List.of(mapper.mapRow(an, 0), mapper.mapRow(binh, 1));
                        });
        var clock =
                Clock.fixed(Instant.parse("2027-01-16T02:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));
        return new BaoCaoService(jdbc, json, clock);
    }

    @Test
    @DisplayName("TC27 – Xuất và đọc lại bảng điểm Excel của lớp đã chốt")
    void tc27XuatExcel() throws Exception {
        var service = baoCaoLop(true);
        var bang = service.xem(91, "HK1");
        var bytes = service.xuat(91, "HK1", bang.reportToken());
        try (var file = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            var sheet = file.getSheet("Bảng điểm");
            assertTrue(sheet.getRow(0).getCell(0).getStringCellValue().contains("10A1"));
            assertEquals("Toán", sheet.getRow(1).getCell(2).getStringCellValue());
            assertEquals(3, sheet.getLastRowNum());
            assertEquals("HS01", sheet.getRow(2).getCell(0).getStringCellValue());
            assertEquals("An", sheet.getRow(2).getCell(1).getStringCellValue());
            assertEquals("8.5", sheet.getRow(2).getCell(2).getStringCellValue());
            assertEquals("HS02", sheet.getRow(3).getCell(0).getStringCellValue());
            assertEquals("Bình", sheet.getRow(3).getCell(1).getStringCellValue());
            assertEquals("7.2", sheet.getRow(3).getCell(2).getStringCellValue());
        }
    }

    @Test
    @DisplayName("TC28 – Từ chối xuất khi một học sinh chưa có bản chốt")
    void tc28ThieuBanChot() throws Exception {
        var service = baoCaoLop(false);
        var bang = service.xem(91, "HK1");
        assertNull(bang.reportToken());
        assertEquals("Cần tổng hợp lại", bang.items().getLast().getLast());
        var loi = assertThrows(LoiNamHoc.class, () -> service.xuat(91, "HK1", "token-cu"));
        assertEquals("STALE_REPORT", loi.getCode());
        assertEquals(409, loi.getStatus().value());
    }

    // Hai ca này kiểm tra nghiệp vụ sau khi bộ kiểm tra quyền ghi năm nguồn cho phép.
    private KetChuyenServiceImpl chuanBiKetChuyen() {
        var clock =
                Clock.fixed(Instant.parse("2027-09-06T02:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));
        var service = new KetChuyenServiceImpl(dao, lop, json, clock, guard);
        ReflectionTestUtils.setField(service, "khoaKy", "khoa-chi-dung-cho-test");
        var nam = new KetChuyenDao.Nam(10, dauNam, LocalDate.of(2027, 6, 30), dauNam, cuoiKy);
        var dich =
                new KetChuyenDao.Nam(
                        11,
                        dauNamMoi,
                        LocalDate.of(2028, 6, 30),
                        dauNamMoi,
                        LocalDate.of(2028, 1, 15));
        var lopCu = new PhanLopDao.Lop(91, 10, "10A1", 10, 40);
        var lopMoi = new PhanLopDao.Lop(101, 11, "11A1", 11, 40);
        var hs =
                new KetChuyenDao.Nguon(
                        31, 1, "HS01", "An", "ACTIVE", 55L, 1, "FINAL", "PROMOTE", null, null, null,
                        null, false);
        when(lop.giaoVu(eq("gv"), anyBoolean())).thenReturn(Optional.of(2L));
        when(lop.lop(List.of(91L), false)).thenReturn(Map.of(91L, lopCu));
        when(lop.lop(eq(List.of(101L, 91L)), anyBoolean()))
                .thenReturn(Map.of(91L, lopCu, 101L, lopMoi));
        when(dao.namHoc(eq(10L), anyBoolean())).thenReturn(Optional.of(nam));
        when(dao.namKeTiep(eq(nam.ketThuc()), anyBoolean())).thenReturn(Optional.of(dich));
        when(dao.danhSachNguon(eq(91L), eq(nam), eq(11L), anyBoolean())).thenReturn(List.of(hs));
        return service;
    }

    private KetChuyenRequest yeuCauChuyen(String token) {
        return new KetChuyenRequest(
                91L, 11L, dauNamMoi, List.of(new KetChuyenRequest.Dong(31L, 101L)), token);
    }

    @Test
    @DisplayName("TC29 – Xem trước lớp dự kiến và chưa ghi kết chuyển")
    void tc29XemTruocLenLop() {
        var service = chuanBiKetChuyen();
        var xem = service.xemTruoc(yeuCauChuyen(null), "gv");
        assertNotNull(xem.previewToken());
        var dong = xem.items().getFirst();
        assertTrue(dong.issues().isEmpty());
        assertEquals("HS01", dong.code());
        assertEquals("11A1", dong.targetClassName());
        verify(guard).kiemTraNamHoc(10);
        verify(dao, never()).taoHoSo(anyLong(), anyLong(), anyLong());
        verify(dao, never()).taoSuKien(anyLong(), anyLong(), anyLong(), anyLong());
        verify(dao, never()).dangKyMon(anyLong(), anyLong(), anyList());
        verify(lop, never()).xepLop(anyLong(), anyLong(), any(), any());
    }

    @Test
    @DisplayName("TC30 – Xác nhận kết chuyển và giữ liên kết với hồ sơ năm cũ")
    void tc30KetChuyen() {
        var service = chuanBiKetChuyen();
        when(dao.taoHoSo(1, 11, 31)).thenReturn(22L);
        when(dao.taoSuKien(31, 22, 55, 101)).thenReturn(77L);
        var xem = service.xemTruoc(yeuCauChuyen(null), "gv");
        var kq = service.xacNhan(yeuCauChuyen(xem.previewToken()), "TC30", "gv");

        assertEquals(List.of(77L), kq.rolloverIds());
        verify(guard).kiemTraLop(91);
        verify(dao).taoHoSo(1, 11, 31);
        verify(dao).taoSuKien(31, 22, 55, 101);
        verify(lop).xepLop(22, 101, dauNamMoi, "Kết chuyển PROMOTE");
        verify(dao).dangKyMon(eq(22L), eq(77L), anyList());
        verify(lop)
                .ghiNhatKy(
                        eq(2L),
                        eq("KET_CHUYEN_NAM_HOC"),
                        eq(77L),
                        eq("CREATE"),
                        contains("\"sourceStudentYearId\":31"));
    }
}
