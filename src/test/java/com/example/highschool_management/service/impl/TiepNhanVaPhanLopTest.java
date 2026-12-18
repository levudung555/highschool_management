package com.example.highschool_management.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.highschool_management.dao.*;
import com.example.highschool_management.dto.request.*;
import com.example.highschool_management.dto.response.*;
import com.example.highschool_management.exception.*;
import com.example.highschool_management.service.*;
import com.example.highschool_management.utils.HocSinhExcel;
import jakarta.validation.Validation;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.*;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.json.JsonMapper;

class TiepNhanVaPhanLopTest {
    private final TiepNhanHocSinhDao dao = mock(TiepNhanHocSinhDao.class);
    private final NamHocWriteGuard guard = mock(NamHocWriteGuard.class);
    private final TiepNhanHocSinhServiceImpl tiepNhan = new TiepNhanHocSinhServiceImpl(dao, guard);
    private final PhanLopDao lop = mock(PhanLopDao.class);
    private final HocKyDao ky = mock(HocKyDao.class);
    private final PhanLopServiceImpl phanLop =
            new PhanLopServiceImpl(lop, ky, JsonMapper.builder().build(), guard);
    private final LocalDate dauNam = LocalDate.of(2026, 9, 5);
    private final LocalDate cuoiNam = LocalDate.of(2027, 6, 30);
    private final BigDecimal diem25 = new BigDecimal("25");

    private void choPhepTiepNhan() {
        when(dao.timMaTaiKhoanGiaoVu("gv")).thenReturn(Optional.of(2L));
        when(dao.tonTaiNamHoc(10)).thenReturn(true);
    }

    @Test
    @DisplayName("TC07 – Tiếp nhận HS01 được 25 điểm vào danh sách chờ phân lớp")
    void tc07TiepNhanHoSo() {
        choPhepTiepNhan();
        var sinh = LocalDate.of(2011, 5, 1);
        var hs = new HocSinhTraCuuResponse(1, "HS01", "Nguyễn An", sinh);
        when(dao.layHoacTaoHocSinh("HS01", "Nguyễn An", sinh)).thenReturn(hs);
        List<HocSinhChuaPhanLopResponse> cho = new ArrayList<>();
        when(dao.layDanhSachChuaPhanLop(10)).thenReturn(cho);
        when(dao.themHoSoNam(eq(1L), eq(10L), isNull(), any()))
                .thenAnswer(
                        call -> {
                            cho.add(
                                    new HocSinhChuaPhanLopResponse(
                                            11,
                                            1,
                                            hs.maNghiepVu(),
                                            hs.hoTen(),
                                            sinh,
                                            null,
                                            call.getArgument(3),
                                            1));
                            return 11L;
                        });

        assertTrue(tiepNhan.layDanhSachChuaPhanLop(10, "gv").isEmpty());
        var req = new TiepNhanHocSinhRequest("HS01", "Nguyễn An", sinh, null, diem25);
        var moi = tiepNhan.tiepNhan(10, req, "gv");
        assertTrue(moi.moiTiepNhan());
        verify(dao).themHoSoNam(1, 10, null, diem25);
        var ds = tiepNhan.layDanhSachChuaPhanLop(10, "gv");
        assertEquals(1, ds.size());
        assertEquals(moi.maHoSoTheoNam(), ds.getFirst().maHoSoTheoNam());
        assertEquals("HS01", ds.getFirst().maNghiepVu());
        assertEquals(diem25, ds.getFirst().diemTuyenSinh());
    }

    @Test
    @DisplayName("TC08 – Nhập Excel thiếu họ tên ở dòng 2")
    void tc08NhapExcel() throws Exception {
        choPhepTiepNhan();
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var excel = new HocSinhExcel(factory.getValidator());
            var service = new TiepNhanHangLoatServiceImpl(dao, tiepNhan, excel, guard);
            var bytes = new ByteArrayOutputStream();
            try (var file = new XSSFWorkbook(new ByteArrayInputStream(service.taiFileMau("gv")))) {
                var row = file.getSheetAt(0).createRow(1);
                row.createCell(0).setCellValue("HS01");
                row.createCell(2).setCellValue("2011-05-01");
                row.createCell(4).setCellValue(25);
                file.write(bytes);
            }
            var upload = new MockMultipartFile("file", "hocsinh.xlsx", null, bytes.toByteArray());
            var kq = service.importExcel(10, upload, "gv");

            assertEquals(0, kq.tiepNhanMoi());
            assertEquals(1, kq.thatBai());
            assertEquals(2, kq.chiTiet().getFirst().dong());
            assertTrue(kq.chiTiet().getFirst().thongBao().contains("họ tên"));
            verify(dao, never()).layHoacTaoHocSinh(any(), any(), any());
            verify(dao, never()).themHoSoNam(anyLong(), anyLong(), any(), any());
        }
    }

    private PhanLopRequest phuongAn(int siSo, BigDecimal diemThuNhat, boolean tuDong) {
        ReflectionTestUtils.setField(phanLop, "khoaKy", "khoa-chi-dung-cho-test");
        when(lop.giaoVu(eq("gv"), anyBoolean())).thenReturn(Optional.of(2L));
        when(ky.timKhoangNgayNamHoc(eq(10), anyBoolean()))
                .thenReturn(Optional.of(new HocKyDao.KhoangNgayNamHoc(dauNam, cuoiNam)));
        var ids = tuDong ? List.of(91L, 92L) : List.of(91L);
        var hs = tuDong ? List.of(12L, 11L) : List.of(12L);
        when(lop.lop(eq(ids), anyBoolean()))
                .thenReturn(
                        Map.of(
                                91L, new PhanLopDao.Lop(91, 10, "10A1", 10, 40),
                                92L, new PhanLopDao.Lop(92, 10, "10A2", 10, 40)));
        when(lop.siSoCaoNhat(ids, dauNam, cuoiNam)).thenReturn(Map.of(91L, siSo));
        when(lop.hoSo(eq(hs), anyBoolean()))
                .thenReturn(
                        Map.of(
                                12L,
                                        new PhanLopDao.HoSo(
                                                12,
                                                10,
                                                "HS02",
                                                "Bình",
                                                diemThuNhat,
                                                1,
                                                true,
                                                false),
                                11L,
                                        new PhanLopDao.HoSo(
                                                11, 10, "HS01", "An", diem25, 1, true, false)));
        return new PhanLopRequest(10, dauNam, hs, tuDong ? null : 91L, tuDong ? ids : null, null);
    }

    @Test
    @DisplayName("TC09 – Xếp theo điểm tuyển sinh từ cao xuống thấp")
    void tc09XepTheoDiem() {
        var req = phuongAn(39, new BigDecimal("24.5"), true);
        var ds = phanLop.xemTruoc(req, "gv").items();
        assertEquals(
                List.of("HS01", "HS02"),
                ds.stream().map(PhanLopResponse.Dong::maNghiepVu).toList());
        assertEquals("10A1", ds.getFirst().tenLop());
        assertEquals("10A2", ds.getLast().tenLop());
    }

    @Test
    @DisplayName("TC10 – Giữ thứ tự chọn khi hai học sinh cùng đạt 25 điểm")
    void tc10BangDiem() {
        var req = phuongAn(39, diem25, true);
        var ds = phanLop.xemTruoc(req, "gv").items();
        assertEquals(
                List.of(12L, 11L), ds.stream().map(PhanLopResponse.Dong::studentYearId).toList());
        assertEquals("10A1", ds.getFirst().tenLop());
        assertEquals("10A2", ds.getLast().tenLop());
    }

    @Test
    @DisplayName("TC11 – Thiếu điểm tuyển sinh khi phân lớp tự động")
    void tc11ThieuDiem() {
        var req = phuongAn(39, null, true);
        var loi = assertThrows(LoiPhanLop.class, () -> phanLop.xemTruoc(req, "gv"));
        assertEquals(12, loi.getIssues().getFirst().id());
        assertTrue(loi.getIssues().getFirst().message().contains("thiếu điểm tuyển sinh"));
        verify(lop, never()).xepLop(anyLong(), anyLong(), any(), any());
    }

    @Test
    @DisplayName("TC12 – Từ chối xếp vào lớp đã đủ 40 học sinh")
    void tc12LopDaDay() {
        var req = phuongAn(40, diem25, false);
        var loi = assertThrows(LoiPhanLop.class, () -> phanLop.xacNhan(req, "TC12", "gv"));
        assertTrue(loi.getIssues().getFirst().message().contains("Không còn chỗ"));
        verify(lop, never()).xepLop(anyLong(), anyLong(), any(), any());
    }
}
