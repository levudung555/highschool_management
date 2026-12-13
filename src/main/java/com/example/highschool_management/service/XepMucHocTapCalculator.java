package com.example.highschool_management.service;

import com.example.highschool_management.enums.MucKetQuaHocTap;
import com.example.highschool_management.enums.MucRenLuyen;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class XepMucHocTapCalculator {
    private static final BigDecimal NGUONG_8 = new BigDecimal("8.0");
    private static final BigDecimal NGUONG_65 = new BigDecimal("6.5");
    private static final BigDecimal NGUONG_5 = new BigDecimal("5.0");
    private static final BigDecimal NGUONG_35 = new BigDecimal("3.5");

    public MucKetQuaHocTap xep(List<BigDecimal> diemSo, List<String> monMuc) {
        if (diemSo == null
                || monMuc == null
                || diemSo.stream().anyMatch(v -> v == null)
                || monMuc.stream().anyMatch(v -> v == null)) return null;
        boolean allLevelD = monMuc.stream().allMatch("D"::equals);
        long levelCd = monMuc.stream().filter("CD"::equals).count();
        long ge8 = diemSo.stream().filter(v -> v.compareTo(NGUONG_8) >= 0).count();
        long ge65 = diemSo.stream().filter(v -> v.compareTo(NGUONG_65) >= 0).count();
        long ge5 = diemSo.stream().filter(v -> v.compareTo(NGUONG_5) >= 0).count();
        boolean all65 = diemSo.stream().allMatch(v -> v.compareTo(NGUONG_65) >= 0);
        boolean all5 = diemSo.stream().allMatch(v -> v.compareTo(NGUONG_5) >= 0);
        boolean noBelow35 = diemSo.stream().noneMatch(v -> v.compareTo(NGUONG_35) < 0);
        if (allLevelD && all65 && ge8 >= 6) return MucKetQuaHocTap.T;
        if (allLevelD && all5 && ge65 >= 6) return MucKetQuaHocTap.K;
        if (levelCd <= 1 && ge5 >= 6 && noBelow35) return MucKetQuaHocTap.D;
        return MucKetQuaHocTap.CD;
    }

    public XepMuc xepVaDieuChinhDoMotMon(List<BigDecimal> diemSo, List<String> monMuc) {
        MucKetQuaHocTap banDau = xep(diemSo, monMuc);
        if (banDau == null) return new XepMuc(null, null, null);

        List<Integer> monGayGiamNhieuMuc = new java.util.ArrayList<>();
        for (int i = 0; i < diemSo.size(); i++) {
            List<BigDecimal> boMon = new java.util.ArrayList<>(diemSo);
            boMon.remove(i);
            MucKetQuaHocTap khiBoMon = xep(boMon, monMuc);
            if (khiBoMon != null && rank(khiBoMon) - rank(banDau) >= 2) {
                monGayGiamNhieuMuc.add(i);
            }
        }
        if (monGayGiamNhieuMuc.size() != 1) return new XepMuc(banDau, banDau, null);
        return new XepMuc(banDau, lenMotMuc(banDau), monGayGiamNhieuMuc.getFirst());
    }

    public MucRenLuyen tongHopRenLuyen(String hk1, String hk2) {
        if (hk1 == null || hk2 == null) return null;
        String[][] bang = {
            {"T", "K", "K", "CD"},
            {"T", "K", "D", "CD"},
            {"K", "K", "D", "CD"},
            {"K", "D", "D", "CD"}
        };
        int i =
                switch (hk1) {
                    case "T" -> 0;
                    case "K" -> 1;
                    case "D" -> 2;
                    case "CD" -> 3;
                    default -> -1;
                };
        int j =
                switch (hk2) {
                    case "T" -> 0;
                    case "K" -> 1;
                    case "D" -> 2;
                    case "CD" -> 3;
                    default -> -1;
                };
        return i < 0 || j < 0 ? null : MucRenLuyen.valueOf(bang[i][j]);
    }

    private int rank(MucKetQuaHocTap muc) {
        return switch (muc) {
            case T -> 4;
            case K -> 3;
            case D -> 2;
            case CD -> 1;
        };
    }

    private MucKetQuaHocTap lenMotMuc(MucKetQuaHocTap muc) {
        return switch (muc) {
            case CD -> MucKetQuaHocTap.D;
            case D -> MucKetQuaHocTap.K;
            case K, T -> MucKetQuaHocTap.T;
        };
    }

    public record XepMuc(
            MucKetQuaHocTap banDau, MucKetQuaHocTap sauDieuChinh, Integer viTriMonGayGiam) {}
}
