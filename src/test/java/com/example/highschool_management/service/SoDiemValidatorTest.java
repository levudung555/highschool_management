package com.example.highschool_management.service;

import static org.junit.jupiter.api.Assertions.*;

import com.example.highschool_management.dto.request.DiemHocSinhRequest;
import com.example.highschool_management.dto.request.LuuDiemRequest;
import com.example.highschool_management.enums.KetQuaDanhGiaMonHoc;
import com.example.highschool_management.exception.AppException;
import com.example.highschool_management.exception.ErrorCode;
import com.example.highschool_management.validator.SoDiemValidator;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class SoDiemValidatorTest {
    private final SoDiemValidator validator = new SoDiemValidator();

    @Test
    void convertsOneDecimalScoreToIntegerTenths() {
        DiemHocSinhRequest request = diem(BigDecimal.valueOf(8.5), null, 0);
        assertEquals(85, validator.diemSoNhan10(request, "NUMBER"));
        assertEquals(0, validator.diemSoNhan10(diem(BigDecimal.ZERO, null, 0), "NUMBER"));
        assertEquals(100, validator.diemSoNhan10(diem(BigDecimal.TEN, null, 0), "NUMBER"));
    }

    @Test
    void rejectsFractionalPrecisionAndWrongAssessmentForm() {
        AppException precision =
                assertThrows(
                        AppException.class,
                        () ->
                                validator.diemSoNhan10(
                                        diem(new BigDecimal("8.55"), null, 0), "NUMBER"));
        assertEquals(ErrorCode.DIEM_SO_KHONG_HOP_LE, precision.getErrorCode());
        AppException form =
                assertThrows(
                        AppException.class,
                        () ->
                                validator.diemSoNhan10(
                                        diem(BigDecimal.ONE, KetQuaDanhGiaMonHoc.D, 0), "NUMBER"));
        assertEquals(ErrorCode.SAI_HINH_THUC_DANH_GIA, form.getErrorCode());
    }

    @Test
    void requiresExactlyOneLevelOutcomeForLevelCourses() {
        assertNull(validator.diemSoNhan10(diem(null, KetQuaDanhGiaMonHoc.CD, 0), "LEVEL"));
        AppException missing =
                assertThrows(
                        AppException.class,
                        () -> validator.diemSoNhan10(diem(null, null, 0), "LEVEL"));
        assertEquals(ErrorCode.SAI_HINH_THUC_DANH_GIA, missing.getErrorCode());
    }

    @Test
    void rejectsDuplicateCellsInRequest() {
        LuuDiemRequest request = new LuuDiemRequest();
        request.setDanhSachDiem(
                List.of(diem(BigDecimal.ONE, null, 0), diem(BigDecimal.valueOf(2), null, 0)));
        AppException duplicate =
                assertThrows(AppException.class, () -> validator.kiemTraYeuCau(request));
        assertEquals(ErrorCode.TRUNG_O_DIEM, duplicate.getErrorCode());
    }

    @Test
    void distinguishesMissingNoteFromExplicitNull() throws Exception {
        var mapper = JsonMapper.builder().build();
        DiemHocSinhRequest omitted = mapper.readValue("{}", DiemHocSinhRequest.class);
        DiemHocSinhRequest explicitNull =
                mapper.readValue("{\"ghi_chu\":null}", DiemHocSinhRequest.class);

        assertFalse(omitted.isGhiChuDuocTruyen());
        assertTrue(explicitNull.isGhiChuDuocTruyen());
    }

    private DiemHocSinhRequest diem(BigDecimal score, KetQuaDanhGiaMonHoc result, int version) {
        DiemHocSinhRequest request = new DiemHocSinhRequest();
        request.setMaHoSoHocSinhTheoNam(5L);
        request.setMaCotDiem(8L);
        request.setDiemSo(score);
        request.setKetQuaDatHoacChuaDat(result);
        request.setPhienBan(version);
        return request;
    }
}
