package com.example.highschool_management.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.highschool_management.dto.request.LocDotNhapDiemRequest;
import com.example.highschool_management.enums.TrangThaiDotNhapDiem;
import com.example.highschool_management.service.DotNhapDiemService;
import com.example.highschool_management.service.KhoaDuLieuService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class ThamSoQuanLyDiemTest {
    @ParameterizedTest
    @ValueSource(
            strings = {
                "ma_hoc_ky=3&tu_khoa=Tx&trang_thai=DANG_MO&kich_thuoc=2",
                "maHocKy=3&tuKhoa=Tx&trangThai=DANG_MO&kichThuoc=2"
            })
    void docBoLocDotNhapDiem(String query) throws Exception {
        DotNhapDiemService service = mock(DotNhapDiemService.class);
        var mvc = MockMvcBuilders.standaloneSetup(new DotNhapDiemController(service)).build();

        mvc.perform(get("/api/v1/dot-nhap-diem?" + query)).andExpect(status().isOk());

        var request = ArgumentCaptor.forClass(LocDotNhapDiemRequest.class);
        verify(service).layDanhSachDotNhapDiem(request.capture());
        assertEquals(3L, request.getValue().getMaHocKy());
        assertEquals("Tx", request.getValue().getTuKhoa());
        assertEquals(TrangThaiDotNhapDiem.DANG_MO, request.getValue().getTrangThai());
        assertEquals(2, request.getValue().getKichThuoc());
        assertEquals(0, request.getValue().getTrang());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ma_lop=5&ma_hoc_ky=3", "maLop=5&maHocKy=3"})
    void docPhamViCauHinhKhoa(String query) throws Exception {
        KhoaDuLieuService service = mock(KhoaDuLieuService.class);
        var mvc = MockMvcBuilders.standaloneSetup(new KhoaDuLieuController(service)).build();

        mvc.perform(get("/api/v1/khoa-du-lieu?" + query)).andExpect(status().isOk());
        verify(service).layCauHinh(5L, 3L);
    }
}
