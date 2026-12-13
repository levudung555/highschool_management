package com.example.highschool_management.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import com.example.highschool_management.dao.DotNhapDiemDao;
import com.example.highschool_management.dao.NhatKyThayDoiDao;
import com.example.highschool_management.dto.request.CreateDotNhapDiemRequest;
import com.example.highschool_management.dto.request.KhoaDotNhapDiemRequest;
import com.example.highschool_management.dto.request.UpdateDotNhapDiemRequest;
import com.example.highschool_management.enums.TrangThaiDotNhapDiem;
import com.example.highschool_management.mapper.DotNhapDiemMapper;
import com.example.highschool_management.model.DotNhapDiem;
import com.example.highschool_management.service.impl.DotNhapDiemServiceImpl;
import com.example.highschool_management.validator.DotNhapDiemValidator;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

class DotNhapDiemTrangThaiTest {
    private DotNhapDiemServiceImpl service;
    private final LocalDate today = LocalDate.of(2026, 12, 9);

    @BeforeEach
    void setUp() {
        DotNhapDiemDao dao = mock(DotNhapDiemDao.class);
        service =
                new DotNhapDiemServiceImpl(
                        dao,
                        mock(NhatKyThayDoiDao.class),
                        new DotNhapDiemMapper(),
                        new DotNhapDiemValidator(dao),
                        JsonMapper.builder().build(),
                        Clock.fixed(
                                Instant.parse("2026-12-09T12:00:00Z"),
                                ZoneId.of("Asia/Ho_Chi_Minh")));
    }

    @Test
    void statusPriorityAndInclusiveDates() {
        assertEquals(TrangThaiDotNhapDiem.DA_KHOA, status(true, today, today, false));
        assertEquals(
                TrangThaiDotNhapDiem.CHUA_BAT_DAU,
                status(false, today.plusDays(1), today.plusDays(1), false));
        assertEquals(TrangThaiDotNhapDiem.DANG_MO, status(false, today, today, false));
        assertEquals(
                TrangThaiDotNhapDiem.NHAP_SAU_HAN,
                status(false, today.minusDays(1), today.minusDays(1), true));
        assertEquals(
                TrangThaiDotNhapDiem.HET_HAN,
                status(false, today.minusDays(1), today.minusDays(1), false));
    }

    @Test
    void createRequestUsesSnakeCaseJsonNames() throws Exception {
        ObjectMapper mapper = JsonMapper.builder().build();
        CreateDotNhapDiemRequest request =
                mapper.readValue(
                        "{\"ma_hoc_ky\":7,\"ten\":\"Nhap diem\",\"ngay_ket_thuc\":\"2026-12-20\",\"danh_sach_cot_diem\":[2]}",
                        CreateDotNhapDiemRequest.class);
        assertEquals(7L, request.getMaHocKy());
        assertEquals(2L, request.getDanhSachCotDiem().getFirst());
        UpdateDotNhapDiemRequest update =
                mapper.readValue(
                        "{\"phien_ban\":2,\"ngay_ket_thuc\":\"2026-12-25\"}",
                        UpdateDotNhapDiemRequest.class);
        assertEquals(2, update.getPhienBan());
        KhoaDotNhapDiemRequest lock =
                mapper.readValue(
                        "{\"phien_ban\":3,\"dang_khoa\":true,\"ly_do\":\"hoan tat\"}",
                        KhoaDotNhapDiemRequest.class);
        assertEquals(true, lock.getDangKhoa());
        assertEquals("hoan tat", lock.getLyDo());
        KhoaDotNhapDiemRequest oldClient =
                mapper.readValue("{\"lyDo\":\"hoan tat\"}", KhoaDotNhapDiemRequest.class);
        assertEquals("hoan tat", oldClient.getLyDo());
    }

    private TrangThaiDotNhapDiem status(
            boolean locked, LocalDate start, LocalDate end, boolean late) {
        DotNhapDiem d = new DotNhapDiem();
        d.setDang_khoa(locked);
        d.setNgay_bat_dau(start);
        d.setNgay_ket_thuc(end);
        d.setCho_phep_nhap_sau_han(late);
        return service.xacDinhTrangThai(d);
    }
}
