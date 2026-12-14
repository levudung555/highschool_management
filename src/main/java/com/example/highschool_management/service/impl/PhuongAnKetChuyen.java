package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.KetChuyenDao.Nam;
import com.example.highschool_management.dao.KetChuyenDao.Nguon;
import com.example.highschool_management.dao.PhanLopDao.Lop;
import com.example.highschool_management.dto.request.KetChuyenRequest;
import com.example.highschool_management.dto.response.KetChuyenResponse.Dong;
import com.example.highschool_management.dto.response.KetChuyenResponse.Loi;
import com.example.highschool_management.exception.LoiNamHoc;

import java.time.LocalDate;
import java.util.*;

// Xem trước và xác nhận dùng chung quy tắc. Không ghi dữ liệu tại đây.
final class PhuongAnKetChuyen {
    private PhuongAnKetChuyen() {}

    static void kiemTraNam(Nam nguon, Nam dich, KetChuyenRequest req, LocalDate homNay) {
        if (dich.id() != req.targetYearId() || dich.batDau().getYear() != nguon.batDau().getYear() + 1) {
            throw new LoiNamHoc(409, "NOT_NEXT_YEAR", "targetYearId", "Cần chọn năm học liền kề sau năm nguồn");
        }
        if (req.starts().isBefore(dich.batDau()) || req.starts().isAfter(dich.ketThuc())) {
            throw new LoiNamHoc(422, "DATE_OUTSIDE_YEAR", "starts", "Ngày vào lớp phải thuộc năm đích");
        }
        if (dich.dauKyMot() == null || homNay.isBefore(dich.dauKyMot()) || homNay.isAfter(dich.cuoiKyMot())) {
            throw new LoiNamHoc(409, "OUTSIDE_FIRST_TERM", "targetYearId",
                    "Chỉ kết chuyển trong học kỳ I của năm đích");
        }
    }

    static List<Dong> danhGia(KetChuyenRequest req, Lop nguon, Map<Long, Nguon> hocSinh,
                              Map<Long, Lop> cacLop, Map<Long, Integer> siSo) {
        List<Dong> ketQua = new ArrayList<>();
        Set<Long> daChon = new HashSet<>();
        Map<Long, Integer> sauKhiThem = new HashMap<>(siSo);

        for (int i = 0; i < req.items().size(); i++) {
            var item = req.items().get(i);
            var hs = hocSinh.get(item.studentYearId());
            var dich = cacLop.get(item.targetClassId());
            String field = "items[" + i + "].";
            List<Loi> loi = new ArrayList<>();
            if (!daChon.add(item.studentYearId())) {
                loi.add(new Loi(field + "studentYearId", "DUPLICATE_STUDENT", "Học sinh bị chọn trùng"));
            } else if (hs == null) {
                loi.add(new Loi(field + "studentYearId", "NOT_IN_SOURCE", "Học sinh không thuộc lớp nguồn cuối năm"));
            } else {
                kiemTraNguon(hs, nguon, field + "studentYearId", loi);
            }
            if (dich == null || dich.nam() != req.targetYearId()) {
                loi.add(new Loi(field + "targetClassId", "INVALID_TARGET_YEAR", "Lớp không thuộc năm đích"));
            } else if (loi.isEmpty()) {
                int khoi = "PROMOTE".equals(hs.quyetDinh()) ? nguon.khoi() + 1 : nguon.khoi();
                if (dich.khoi() != khoi) {
                    loi.add(new Loi(field + "targetClassId", "INVALID_GRADE", hs.ten() + " cần lớp khối " + khoi));
                } else if (sauKhiThem.merge(dich.id(), 1, Integer::sum) > dich.sucChua()) {
                    loi.add(new Loi(field + "targetClassId", "CLASS_FULL", dich.ten() + " không đủ chỗ"));
                }
            }
            ketQua.add(new Dong(item.studentYearId(), hs == null ? null : hs.ma(), hs == null ? null : hs.ten(),
                    hs == null ? null : hs.quyetDinh(), item.targetClassId(), dich == null ? null : dich.ten(), loi));
        }
        return ketQua;
    }

    private static void kiemTraNguon(Nguon hs, Lop lop, String field, List<Loi> loi) {
        if (hs.ketChuyen() != null) {
            loi.add(new Loi(field, "ALREADY_APPLIED", hs.canDoiChieu()
                    ? "Đã kết chuyển, cần đối chiếu lại kết quả nguồn" : "Đã kết chuyển"));
        } else if (!"ACTIVE".equals(hs.trangThai())) {
            loi.add(new Loi(field, "INACTIVE_SOURCE", "Hồ sơ nguồn không còn hoạt động"));
        } else if (hs.daCoHoSoDich() != null) {
            loi.add(new Loi(field, "TARGET_EXISTS", "Học sinh đã có hồ sơ năm đích"));
        } else if (hs.tongHop() == null) {
            loi.add(new Loi(field, "FINAL_REQUIRED", "Chưa có kết quả cả năm FINAL của lớp nguồn"));
        } else if (!"FINAL".equals(hs.trangThaiTongHop())) {
            loi.add(new Loi(field, "SUMMARY_NOT_FINAL", "Kết quả tổng hợp đã thay đổi, cần chốt lại trước khi kết chuyển"));
        } else if ("PENDING".equals(hs.quyetDinh())) {
            loi.add(new Loi(field, "PENDING", "Đang chờ đánh giá lại"));
        } else if ("COMPLETE".equals(hs.quyetDinh())) {
            loi.add(new Loi(field, "COMPLETE", "Đã hoàn thành chương trình, không tạo lớp mới"));
        } else if (!"REPEAT".equals(hs.quyetDinh()) && !("PROMOTE".equals(hs.quyetDinh()) && lop.khoi() < 12)) {
            loi.add(new Loi(field, "INVALID_DECISION", "Thiếu quyết định hoặc quyết định không phù hợp với khối"));
        }
    }
}
