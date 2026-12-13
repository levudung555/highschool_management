package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.PhanLopDao.*;
import com.example.highschool_management.dto.request.PhanLopRequest;
import com.example.highschool_management.dto.response.PhanLopResponse.Dong;
import com.example.highschool_management.exception.LoiPhanLop;
import com.example.highschool_management.exception.LoiPhanLop.DongLoi;

import java.util.*;

// Không truy cập DB. Cả xem trước và xác nhận đều chạy cùng thuật toán.
final class PhuongAnPhanLop {
    private PhuongAnPhanLop() {}

    static List<Dong> chiaLop(PhanLopRequest request, List<Long> thuTuLop,
                              Map<Long, Lop> lop, Map<Long, Integer> siSo,
                              Map<Long, HoSo> hoSo, Map<Long, List<Mon>> mon) {
        var loi = new ArrayList<DongLoi>();
        var daChon = new HashSet<Long>();
        var choTrong = new ArrayDeque<Lop>();
        for (int i = 0; i < thuTuLop.size(); i++) {
            long id = thuTuLop.get(i);
            Lop l = lop.get(id);
            String field = request.tuDong() ? "classIds[" + i + "]" : "classId";
            if (!daChon.add(id)) {
                loi.add(new DongLoi(field, id, "Lớp bị chọn trùng"));
            } else if (l == null || l.nam() != request.yearId() || l.khoi() != 10) {
                loi.add(new DongLoi(field, id, "Cần chọn lớp khối 10 thuộc năm tiếp nhận đã tạo ở UC01"));
            } else {
                int conLai = l.sucChua() - siSo.getOrDefault(id, 0);
                // Chỉ tạo tối đa số chỗ mà nhóm này cần.
                for (int j = 0; j < conLai && choTrong.size() < request.studentYearIds().size(); j++) {
                    choTrong.add(l);
                }
            }
        }

        Map<Long, Integer> viTri = new HashMap<>();
        var danhSach = new ArrayList<HoSo>();
        for (int i = 0; i < request.studentYearIds().size(); i++) {
            long id = request.studentYearIds().get(i);
            HoSo hs = hoSo.get(id);
            String field = "studentYearIds[" + i + "]";
            if (viTri.putIfAbsent(id, i) != null) {
                loi.add(new DongLoi(field, id, "Hồ sơ bị chọn trùng"));
            } else if (hs == null || hs.nam() != request.yearId() || !hs.daTiepNhan()) {
                loi.add(new DongLoi(field, id, "Cần hồ sơ tiếp nhận đang hoạt động thuộc năm đã chọn"));
            } else if (hs.daXepLop()) {
                loi.add(new DongLoi(field, id, hs.ma() + " đã được phân lớp"));
            } else if (request.tuDong() && hs.diem() == null) {
                loi.add(new DongLoi(field, id, hs.ma() + " thiếu điểm tuyển sinh"));
            } else {
                danhSach.add(hs);
            }
        }
        if (!loi.isEmpty()) {
            throw new LoiPhanLop(loi);
        }

        // List.sort ổn định: giáo vụ quyết định thứ tự các em bằng điểm qua studentYearIds.
        if (request.tuDong()) {
            danhSach.sort(Comparator.comparing(HoSo::diem).reversed());
        }
        var ketQua = new ArrayList<Dong>();
        for (HoSo hs : danhSach) {
            Lop dich = choTrong.poll();
            if (dich == null) {
                loi.add(new DongLoi("studentYearIds[" + viTri.get(hs.id()) + "]", hs.id(),
                        "Không còn chỗ cho " + hs.ma() + ". Hãy chọn thêm lớp hoặc giảm số học sinh."));
            } else {
                ketQua.add(new Dong(hs.id(), hs.ma(), hs.ten(), hs.diem(), dich.id(), dich.ten(),
                        mon.getOrDefault(dich.id(), List.of()).size()));
            }
        }
        if (!loi.isEmpty()) {
            throw new LoiPhanLop(loi);
        }
        return ketQua;
    }
}
