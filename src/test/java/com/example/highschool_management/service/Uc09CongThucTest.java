package com.example.highschool_management.service;

import static org.junit.jupiter.api.Assertions.*;

import com.example.highschool_management.enums.MucKetQuaHocTap;
import com.example.highschool_management.enums.QuyetDinhCuoiNam;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class Uc09CongThucTest {
    private final TinhKetQuaMonHocCalculator tinhMon = new TinhKetQuaMonHocCalculator();
    private final XepMucHocTapCalculator xep = new XepMucHocTapCalculator();
    private final XetKetQuaCuoiNamCalculator xet = new XetKetQuaCuoiNamCalculator();

    @Test
    void semesterAndYearAveragesUseHalfUpAndConfiguredTxCount() {
        assertEquals(new BigDecimal("7.7"), tinhMon.tinhDiemHocKy(List.of(70, 80, 60, 90), 2));
        assertEquals(
                new BigDecimal("8.1"),
                tinhMon.tinhDiemCaNam(new BigDecimal("7.7"), new BigDecimal("8.3")));
    }

    @Test
    void zeroIsARealScoreAndMissingIsNotConvertedToZero() {
        assertEquals(new BigDecimal("5.6"), tinhMon.tinhDiemHocKy(List.of(0, 0, 60, 90), 2));
        assertNull(tinhMon.tinhDiemHocKy(List.of(70, 60, 90), 2));
        assertNull(tinhMon.tinhDiemCaNam(new BigDecimal("7.0"), null));
    }

    @Test
    void levelCoursesRequireAllAttempts() {
        assertEquals("D", tinhMon.tinhMonMuc(List.of("D", "D")));
        assertEquals("CD", tinhMon.tinhMonMuc(List.of("D", "CD")));
        assertNull(tinhMon.tinhMonMuc(java.util.Arrays.asList("D", null)));
    }

    @Test
    void academicThresholdsUseSixSubjectsAndDoNotLowerTheCount() {
        List<BigDecimal> tot = scores("8.0", 6);
        tot = new java.util.ArrayList<>(tot);
        tot.add(new BigDecimal("7.0"));
        assertEquals(MucKetQuaHocTap.T, xep.xep(tot, List.of("D")));
        assertEquals(MucKetQuaHocTap.K, xep.xep(scores("6.5", 6), List.of("D")));
        assertEquals(MucKetQuaHocTap.D, xep.xep(scores("5.0", 6), List.of("CD")));
        List<BigDecimal> mucDat = scores("5.0", 6);
        mucDat = new java.util.ArrayList<>(mucDat);
        mucDat.add(new BigDecimal("3.5"));
        assertEquals(MucKetQuaHocTap.D, xep.xep(mucDat, List.of("CD")));
        assertEquals(MucKetQuaHocTap.CD, xep.xep(scores("8.0", 6), List.of("CD", "CD")));
        assertEquals(MucKetQuaHocTap.CD, xep.xep(scores("8.0", 5), List.of("D")));
        assertEquals(
                MucKetQuaHocTap.CD,
                xep.xep(
                        List.of(
                                new BigDecimal("3.4"),
                                new BigDecimal("8"),
                                new BigDecimal("8"),
                                new BigDecimal("8"),
                                new BigDecimal("8"),
                                new BigDecimal("8")),
                        List.of("D")));
        assertNull(xep.xep(java.util.Arrays.asList(new BigDecimal("8.0"), null), List.of("D")));
    }

    @Test
    void adjustsOnlyWhenOneSubjectAloneDropsTheResultByTwoLevels() {
        List<BigDecimal> scores = new java.util.ArrayList<>(scores("8.0", 6));
        scores.add(new BigDecimal("4.0"));
        var oneCause = xep.xepVaDieuChinhDoMotMon(scores, List.of("D"));
        assertEquals(MucKetQuaHocTap.D, oneCause.banDau());
        assertEquals(MucKetQuaHocTap.K, oneCause.sauDieuChinh());
        assertEquals(6, oneCause.viTriMonGayGiam());

        scores.add(new BigDecimal("4.0"));
        var multipleCauses = xep.xepVaDieuChinhDoMotMon(scores, List.of("D"));
        assertEquals(MucKetQuaHocTap.D, multipleCauses.banDau());
        assertEquals(MucKetQuaHocTap.D, multipleCauses.sauDieuChinh());
        assertNull(multipleCauses.viTriMonGayGiam());
    }

    @Test
    void annualConductUsesAllSixteenExplicitCombinations() {
        String[][] expected = {
            {"T", "K", "K", "CD"},
            {"T", "K", "D", "CD"},
            {"K", "K", "D", "CD"},
            {"K", "D", "D", "CD"}
        };
        String[] values = {"T", "K", "D", "CD"};
        for (int i = 0; i < 4; i++)
            for (int j = 0; j < 4; j++)
                assertEquals(expected[i][j], xep.tongHopRenLuyen(values[i], values[j]).name());
        assertNull(xep.tongHopRenLuyen("T", null));
    }

    @Test
    void endOfYearDecisionSeparatesPendingAndGradeTwelveCompletion() {
        assertEquals(
                QuyetDinhCuoiNam.PROMOTE,
                xet.xet(10, MucKetQuaHocTap.D, MucKetQuaHocTap.T, 45, true, false));
        assertEquals(
                QuyetDinhCuoiNam.REPEAT,
                xet.xet(11, MucKetQuaHocTap.D, MucKetQuaHocTap.T, 46, true, false));
        assertEquals(
                QuyetDinhCuoiNam.COMPLETE,
                xet.xet(12, MucKetQuaHocTap.K, MucKetQuaHocTap.D, 0, true, false));
        assertEquals(
                QuyetDinhCuoiNam.PENDING,
                xet.xet(10, MucKetQuaHocTap.CD, MucKetQuaHocTap.T, 0, true, true));
    }

    private static List<BigDecimal> scores(String score, int count) {
        return java.util.stream.IntStream.range(0, count)
                .mapToObj(i -> new BigDecimal(score))
                .toList();
    }
}
