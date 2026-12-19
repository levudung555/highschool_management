package com.example.highschool_management.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.highschool_management.controller.KetChuyenController;
import com.example.highschool_management.controller.TongHopController;
import com.example.highschool_management.dao.*;
import com.example.highschool_management.dao.jdbc.KetChuyenDaoImpl;
import com.example.highschool_management.dto.request.*;
import com.example.highschool_management.dto.response.*;
import com.example.highschool_management.enums.GiaiDoanTongHop;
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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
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
    @DisplayName("TC26 – Kiểm tra điều kiện chốt học kỳ khi thiếu đánh giá rèn luyện")
    void tc26ChotHocKy() throws Exception {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(
                        "gv", "", List.of(new SimpleGrantedAuthority("ROLE_OFFICE"))));
        when(tk.findByTenDangNhap("gv"))
                .thenReturn(
                        Optional.of(
                                TaiKhoan.builder()
                                        .maDinhDanh(2)
                                        .vaiTro("OFFICE")
                                        .dangHoatDong(true)
                                        .build()));
        var service = hocKyMot(false);
        when(repo.layRenLuyen(List.of(11L), 19, 20)).thenReturn(List.of());
        var mvc = MockMvcBuilders.standaloneSetup(new TongHopController(service))
                .setControllerAdvice(new GlobalExceptionHander())
                .build();

        String hs = "$.result.danh_sach_hoc_sinh[0]";
        mvc.perform(post("/api/v1/tong-hop/xem-truoc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(yeuCauHocKyMot())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.duoc_phep_chot").value(false))
                .andExpect(jsonPath("$.result.preview_token").doesNotExist())
                .andExpect(jsonPath("$.result.so_hoc_sinh_thieu_du_lieu").value(1))
                .andExpect(jsonPath(hs + ".ma_nghiep_vu_hoc_sinh").value("HS01"))
                .andExpect(jsonPath(hs + ".du_du_lieu").value(false))
                .andExpect(jsonPath(hs + ".danh_sach_loi[0].ma_loi").value("THIEU_REN_LUYEN"))
                .andExpect(jsonPath(hs + ".danh_sach_loi[0].noi_dung")
                        .value("Thiếu mức rèn luyện bắt buộc"));

        // API không cấp token cho lớp thiếu dữ liệu. Dùng chữ ký thực trong bản nháp
        // để kiểm tra độc lập bước từ chối chốt kể cả khi chữ ký hợp lệ.
        var banNhap = ArgumentCaptor.forClass(String.class);
        verify(repo)
                .luuTongHop(eq(11L), eq(91L), eq("HK1"), eq(1), eq("DRAFT"),
                        banNhap.capture(), isNull());
        var req = new ChotTongHopRequest();
        req.setMaLop(91L);
        req.setGiaiDoanTongHop(GiaiDoanTongHop.HK1);
        req.setPreviewToken(json.readTree(banNhap.getValue()).get("source_preview_token").asString());
        mvc.perform(post("/api/v1/tong-hop/chot")
                        .header("Idempotency-Key", "TC26")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(req)))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.code").value(1404))
                .andExpect(jsonPath("$.message").value("Dữ liệu chưa đủ điều kiện tổng hợp hoặc chốt"));
        verify(repo, never()).chuyenFinalThanhStale(anyLong(), any());
        verify(repo, never())
                .luuTongHop(anyLong(), anyLong(), any(), anyInt(), eq("FINAL"), any(), any());
        verify(repo, never()).ghiYeuCau(anyLong(), any(), any(), any(), any());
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

    // TC29 kiểm tra xem trước sau khi bộ kiểm tra quyền ghi năm nguồn cho phép.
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

    private ResultSet dongLichSu(long hoSo, String ma, String ten, long suKien, long lopDich)
            throws SQLException {
        var rs = mock(ResultSet.class);
        when(rs.getLong("ho_so")).thenReturn(hoSo);
        when(rs.getString("ma_nghiep_vu")).thenReturn(ma);
        when(rs.getString("ho_ten")).thenReturn(ten);
        when(rs.getObject("tong_hop", Long.class)).thenReturn(hoSo + 100);
        when(rs.getString("trang_thai_tong_hop")).thenReturn("FINAL");
        when(rs.getString("quyet_dinh_cuoi_nam")).thenReturn("PROMOTE");
        when(rs.getObject("ket_chuyen", Long.class)).thenReturn(suKien);
        when(rs.getObject("ban_ket_chuyen", Integer.class)).thenReturn(1);
        when(rs.getObject("ma_lop_dich", Long.class)).thenReturn(lopDich);
        when(rs.getBoolean("doi_chieu")).thenReturn(false);
        return rs;
    }

    @Test
    @DisplayName("TC30 – Tra cứu lịch sử kết chuyển")
    void tc30TraCuuLichSuKetChuyen() throws Exception {
        var nam = new KetChuyenDao.Nam(9, LocalDate.of(2025, 9, 5), LocalDate.of(2026, 6, 30),
                LocalDate.of(2025, 9, 5), LocalDate.of(2026, 1, 15));
        var lopNguon = new PhanLopDao.Lop(82, nam.id(), "10A2", 10, 40);
        int lop11A2 = 96;
        int lop11A1 = 95;
        when(lop.giaoVu("gv", false)).thenReturn(Optional.of(2L));
        when(lop.lop(List.of(82L), false)).thenReturn(Map.of(82L, lopNguon));

        var jdbc = mock(JdbcTemplate.class);
        var lichSu = spy(new KetChuyenDaoImpl(jdbc));
        doReturn(Optional.of(nam)).when(lichSu).namHoc(9L, false);
        var an = dongLichSu(31, "HS01", "An", 77, lop11A2);
        var binh = dongLichSu(32, "HS02", "Bình", 78, lop11A1);
        when(jdbc.query(contains("FROM ket_chuyen_nam_hoc"), any(RowMapper.class), eq(82L), eq(9L)))
                .thenAnswer(call -> {
                    RowMapper<?> mapper = call.getArgument(1);
                    return List.of(mapper.mapRow(an, 0), mapper.mapRow(binh, 1));
                });

        var clock = Clock.fixed(Instant.parse("2026-12-18T02:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));
        var service = new KetChuyenServiceImpl(lichSu, lop, json, clock, guard);
        var mvc = MockMvcBuilders.standaloneSetup(new KetChuyenController(service)).build();
        var giaoVu = new UsernamePasswordAuthenticationToken(
                "gv", "", List.of(new SimpleGrantedAuthority("ROLE_OFFICE")));
        mvc.perform(get("/api/v1/rollovers")
                        .param("sourceClassId", Long.toString(lopNguon.id()))
                        .principal(giaoVu))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].studentYearId").value(31))
                .andExpect(jsonPath("$[0].code").value("HS01"))
                .andExpect(jsonPath("$[0].name").value("An"))
                .andExpect(jsonPath("$[0].rolloverId").value(77))
                .andExpect(jsonPath("$[0].targetClassId").value(lop11A2))
                .andExpect(jsonPath("$[0].decision").value("PROMOTE"))
                .andExpect(jsonPath("$[0].summaryStatus").value("FINAL"))
                .andExpect(jsonPath("$[0].needsReview").value(false))
                .andExpect(jsonPath("$[1].studentYearId").value(32))
                .andExpect(jsonPath("$[1].code").value("HS02"))
                .andExpect(jsonPath("$[1].name").value("Bình"))
                .andExpect(jsonPath("$[1].rolloverId").value(78))
                .andExpect(jsonPath("$[1].targetClassId").value(lop11A1))
                .andExpect(jsonPath("$[1].decision").value("PROMOTE"))
                .andExpect(jsonPath("$[1].summaryStatus").value("FINAL"))
                .andExpect(jsonPath("$[1].needsReview").value(false));

        // Trạng thái APPLIED được lọc trong truy vấn, không phải trường summaryStatus.
        var sql = ArgumentCaptor.forClass(String.class);
        verify(jdbc).query(sql.capture(), any(RowMapper.class), eq(82L), eq(9L));
        assertTrue(sql.getValue().contains("g.ma_lop = ?"));
        assertTrue(sql.getValue().contains("h.ma_nam_hoc = ?"));
        assertTrue(sql.getValue().contains("r.trang_thai = 'APPLIED'"));
        verify(lop).giaoVu("gv", false);
        verify(lop).lop(List.of(82L), false);
        verify(lichSu).namHoc(9L, false);
        verify(lichSu).danhSachKetChuyenDaApDung(82L, nam);
        verifyNoMoreInteractions(lichSu, lop, jdbc);
        verifyNoInteractions(guard);
    }
}
