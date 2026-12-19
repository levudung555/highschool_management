package com.example.highschool_management.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.highschool_management.dao.*;
import com.example.highschool_management.dto.request.*;
import com.example.highschool_management.dto.response.*;
import com.example.highschool_management.exception.*;
import com.example.highschool_management.model.LopHoc;
import com.example.highschool_management.model.TaiKhoan;
import com.example.highschool_management.service.*;
import java.sql.ResultSet;
import java.time.*;
import java.util.*;
import javax.sql.DataSource;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@ActiveProfiles("test")
class DangNhapVaNamHocTest {
    @MockitoBean private DataSource dataSource;

    @MockitoBean(name = "initData", enforceOverride = true)
    private CommandLineRunner initData;

    @MockitoBean private TaiKhoanDao taiKhoan;
    @MockitoBean private InvalidatedTokenDao tokenDaHuy;
    @MockitoBean private JdbcTemplate jdbc;
    @Autowired private PasswordEncoder encoder;
    @Autowired private WebApplicationContext context;
    private MockMvc mvc;

    @BeforeEach
    void chuanBi() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private ResultActions dangNhap(String matKhau, boolean hoatDong) throws Exception {
        return dangNhap("giaovu", "OFFICE", matKhau, hoatDong);
    }

    private ResultActions dangNhap(String ten, String vaiTro, String matKhau, boolean hoatDong)
            throws Exception {
        var taiKhoanTest =
                TaiKhoan.builder()
                        .tenDangNhap(ten)
                        .vaiTro(vaiTro)
                        .matKhauDaBam(encoder.encode("MatKhauTest"))
                        .dangHoatDong(hoatDong)
                        .build();
        when(taiKhoan.findByTenDangNhap(ten)).thenReturn(Optional.of(taiKhoanTest));
        return mvc.perform(
                post("/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                JsonMapper.builder()
                                        .build()
                                        .writeValueAsBytes(
                                                new AuthenticationRequest(ten, matKhau))));
    }

    @Test
    @DisplayName("TC01 – Đăng nhập thành công bằng tài khoản admin")
    void tc01DangNhapDung() throws Exception {
        var body =
                dangNhap("admin", "ADMIN", "MatKhauTest", true)
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.code").value(1000))
                        .andExpect(jsonPath("$.result.authenticated").value(true))
                        .andExpect(jsonPath("$.result.token").isNotEmpty())
                        .andReturn()
                        .getResponse()
                        .getContentAsByteArray();
        String token = JsonMapper.builder().build().readTree(body).at("/result/token").asString();
        var rs = mock(ResultSet.class);
        when(rs.getString(2)).thenReturn("Quản trị trường");
        when(rs.getString(3)).thenReturn("ADMIN");
        when(jdbc.queryForObject(contains("FROM tai_khoan"), any(RowMapper.class), eq("admin")))
                .thenAnswer(call -> call.<RowMapper<?>>getArgument(1).mapRow(rs, 0));
        mvc.perform(get("/api/v1/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("admin"))
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    @DisplayName("TC02 – Sai mật khẩu")
    void tc02SaiMatKhau() throws Exception {
        dangNhap("SaiMatKhau", true)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1001))
                .andExpect(jsonPath("$.result.token").doesNotExist());
    }

    @Test
    @DisplayName("TC03 – Ngừng truy cập khi tài khoản bị khóa")
    void tc03TaiKhoanDaKhoa() throws Exception {
        dangNhap("MatKhauTest", false)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1001))
                .andExpect(jsonPath("$.result.token").doesNotExist());
    }

    @Test
    @DisplayName("TC04 – Tạo lớp 10A1 có sức chứa 40 học sinh")
    void tc04TaoLop() {
        var lop = mock(LopHocDao.class);
        var ky = mock(HocKyDao.class);
        var guard = mock(NamHocWriteGuard.class);
        var service = new LopHocServiceImpl(lop, ky, mock(PhanLopDao.class), guard);
        var nam =
                new HocKyDao.KhoangNgayNamHoc(LocalDate.of(2026, 9, 5), LocalDate.of(2027, 6, 30));
        when(ky.timKhoangNgayNamHoc(10, true)).thenReturn(Optional.of(nam));
        when(lop.them(any())).thenReturn(91);

        assertEquals(91, service.tao(10, new TaoLopHocRequest("10A1", 10, 40)).id());

        verify(guard).kiemTraNamHoc(10);
        var captor = ArgumentCaptor.forClass(LopHoc.class);
        verify(lop).them(captor.capture());
        var moi = captor.getValue();
        assertEquals(10, moi.getMa_nam_hoc());
        assertEquals("10A1", moi.getTen());
        assertEquals(10, moi.getKhoi_lop());
        assertEquals(40, moi.getSi_so_toi_da());
    }

    @Test
    @DisplayName("TC05 – Phân công GV01 dạy Toán lớp 10A1 và kiểm tra quyền xem sổ điểm")
    @WithMockUser(username = "GV01", roles = "TEACHER")
    void tc05PhanCongDay() {
        var dao = mock(PhanCongDao.class);
        var so = mock(SoDiemDao.class);
        var phanCong =
                new PhanCongServiceImpl(
                        dao,
                        mock(CauHinhMonLopDao.class),
                        JsonMapper.builder().build(),
                        mock(NamHocWriteGuard.class));
        var quyen = new QuyenNhapDiemServiceImpl(so, taiKhoan);
        var gv =
                TaiKhoan.builder()
                        .tenDangNhap("GV01")
                        .vaiTro("TEACHER")
                        .maCanBo(7)
                        .dangHoatDong(true)
                        .build();
        when(taiKhoan.findByTenDangNhap("GV01")).thenReturn(Optional.of(gv));
        when(dao.timMaTaiKhoanAdmin("admin")).thenReturn(Optional.of(1L));
        when(dao.khoaMonLop(15)).thenReturn(Optional.of(new PhanCongDao.MonLop(91, 19, 10, 10, 1)));
        when(dao.tonTaiCanBo(7)).thenReturn(true);
        var toan =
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
                        LocalDate.of(2027, 1, 15));
        when(so.layPhamVi(15)).thenReturn(Optional.of(toan));
        Set<Long> daPhanCong = new HashSet<>();
        doAnswer(
                        call -> {
                            daPhanCong.add(call.getArgument(1));
                            return null;
                        })
                .when(dao)
                .themGiaoVien(eq(15L), anyLong());
        when(so.phanCongGiangDay(7, 15)).thenAnswer(call -> daPhanCong.contains(7L));

        assertEquals(
                ErrorCode.KHONG_CO_QUYEN_XEM_SO_DIEM,
                assertThrows(AppException.class, () -> quyen.kiemTraQuyenXemSoDiem(15L))
                        .getErrorCode());
        phanCong.phanCongGiangDay(
                15, new PhanCongGiangDayRequest(List.of(7L), 1, "Đầu năm"), "admin");
        verify(dao).themGiaoVien(15, 7);
        assertDoesNotThrow(() -> quyen.kiemTraQuyenXemSoDiem(15L));
    }

    @Test
    @DisplayName("TC06 – Từ chối giáo viên truy cập API cột điểm dành cho admin")
    void tc06GioiHanQuyen() throws Exception {
        var body =
                dangNhap("GV01", "TEACHER", "MatKhauTest", true)
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.result.authenticated").value(true))
                        .andExpect(jsonPath("$.result.token").isNotEmpty())
                        .andReturn()
                        .getResponse()
                        .getContentAsByteArray();
        String token = JsonMapper.builder().build().readTree(body).at("/result/token").asString();

        mvc.perform(
                        get("/api/v1/cot-diem")
                                .param("ma_hoc_ky", "19")
                                .param("loai", "TX")
                                .header("Authorization", "Bearer " + token))
                .andExpect(handler().methodName("layDanhSachCotDiem"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(1004))
                .andExpect(jsonPath("$.result").doesNotExist());
        verifyNoInteractions(jdbc);
    }
}
