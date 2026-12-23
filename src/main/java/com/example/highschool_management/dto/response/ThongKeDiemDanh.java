package com.example.highschool_management.dto.response;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public record ThongKeDiemDanh(
        String className, LocalDate day, String shift, int present,
        List<HocSinh> excused, List<HocSinh> unexcused, int unmarked) {

    public record HocSinh(String name, String code) {}

    public static ThongKeDiemDanh tuPhieu(String tenLop, LocalDate ngay, String buoi,
                                        List<PhieuDiemDanhResponse.Dong> danhSach) {
        int coMat = 0;
        int chuaGhi = 0;
        var coPhep = new ArrayList<HocSinh>();
        var khongPhep = new ArrayList<HocSinh>();
        for (var hs : danhSach) {
            switch (hs.status()) {
                case "PRESENT" -> coMat++;
                case "P" -> coPhep.add(new HocSinh(hs.name(), hs.code()));
                case "K" -> khongPhep.add(new HocSinh(hs.name(), hs.code()));
                case null, default -> chuaGhi++;
            }
        }
        return new ThongKeDiemDanh(tenLop, ngay, buoi, coMat, coPhep, khongPhep, chuaGhi);
    }
}
