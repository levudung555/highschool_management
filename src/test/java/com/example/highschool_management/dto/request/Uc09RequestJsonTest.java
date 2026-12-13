package com.example.highschool_management.dto.request;

import static org.junit.jupiter.api.Assertions.*;

import com.example.highschool_management.enums.GiaiDoanTongHop;
import com.example.highschool_management.enums.LoaiDanhGiaLai;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

class Uc09RequestJsonTest {
    private final ObjectMapper mapper = JsonMapper.builder().build();

    @Test
    void readsSnakeCasePreviewAndCommitRequests() throws Exception {
        XemTruocTongHopRequest preview =
                mapper.readValue(
                        "{\"ma_lop\":4,\"giai_doan_tong_hop\":\"HK1\"}",
                        XemTruocTongHopRequest.class);
        assertEquals(4L, preview.getMaLop());
        assertEquals(GiaiDoanTongHop.HK1, preview.getGiaiDoanTongHop());
        ChotTongHopRequest commit =
                mapper.readValue(
                        "{\"ma_lop\":4,\"giai_doan_tong_hop\":\"YEAR\",\"preview_token\":\"p\"}",
                        ChotTongHopRequest.class);
        assertEquals("p", commit.getPreviewToken());
    }

    @Test
    void reassessmentDoesNotAcceptApproverIdentityFromTheRequest() throws Exception {
        TaoDanhGiaLaiRequest request =
                mapper.readValue(
                        "{\"ma_ho_so_hoc_sinh_theo_nam\":31,\"loai\":\"SUBJECT\",\"ma_mon_hoc\":2,\"gia_tri_danh_gia\":\"6.5\",\"can_cu\":\"approved record\"}",
                        TaoDanhGiaLaiRequest.class);
        assertEquals(31L, request.getMaHoSoHocSinhTheoNam());
        assertEquals(LoaiDanhGiaLai.SUBJECT, request.getLoai());
        assertThrows(
                NoSuchFieldException.class,
                () -> request.getClass().getDeclaredField("maTaiKhoanNguoiDuyet"));
    }
}
