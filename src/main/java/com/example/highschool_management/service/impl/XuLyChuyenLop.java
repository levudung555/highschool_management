package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.*;
import com.example.highschool_management.dao.PhanLopDao.Lop;
import com.example.highschool_management.dao.PhanLopDao.Mon;
import com.example.highschool_management.dto.request.ChuyenLopRequest;
import com.example.highschool_management.dto.response.HoSoHocSinhResponse.*;
import com.example.highschool_management.exception.LoiNamHoc;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

@Component
@RequiredArgsConstructor
class XuLyChuyenLop {
    private static final String ROUTE = "/api/v1/transfers";
    private final HoSoHocSinhDao dao;
    private final PhanLopDao lop;
    private final DangKyMonDao mon;
    private final HocKyDao hocKy;
    private final ObjectMapper json;

    // Chạy trong giao dịch của service. Tài khoản đã được khóa trước khi đọc khóa chống lặp.
    ChuyenLop thucHien(ChuyenLopRequest req, String key, long actor) {
        if (key == null || key.isBlank() || key.length() > 255) {
            throw new LoiNamHoc(422, "INVALID_KEY", "Idempotency-Key", "Cần khóa yêu cầu từ 1 đến 255 ký tự");
        }
        String hash = maBam(req);
        var daXuLy = lop.ketQuaCu(actor, ROUTE, key);
        if (daXuLy.isPresent()) {
            if (!hash.equals(daXuLy.get().maBam())) {
                throw new LoiNamHoc(409, "KEY_REUSED", "Idempotency-Key", "Khóa đã dùng cho nội dung khác");
            }
            return json.readValue(daXuLy.get().phanHoi(), ChuyenLop.class);
        }

        long id = req.studentYearId();
        List<Long> haiLop = List.of(req.fromClassId(), req.toClassId());
        Lop dich = kiemTraLop(req, haiLop);
        QuaTrinh cu = kiemTraLichSu(req);
        if (dao.dongLop(cu.membershipId(), req.starts(), req.version()) != 1) {
            throw HoSoHocSinhServiceImpl.loiPhienBan("version");
        }
        // Ngày chuyển là ngày đầu tiên ở lớp mới, không còn tính vào lớp cũ.
        long maMoi = lop.xepLop(id, dich.id(), req.starts(), req.reason().strip());
        var truoc = new QuaTrinh(cu.membershipId(), cu.classId(), cu.className(), cu.grade(),
                cu.starts(), req.starts(), cu.reason(), cu.version() + 1);
        var sau = new QuaTrinh(maMoi, dich.id(), dich.ten(), dich.khoi(), req.starts(), null, req.reason().strip(), 1);

        var danhSach = lop.monHoc(haiLop, req.starts());
        var review = monKhacNhau(danhSach, dich.id());
        // Môn riêng được tạo ngay với cờ đối chiếu. Chỉ bổ sung đăng ký thường cho môn chung.
        var monChung = danhSach.stream().filter(m -> m.lop() == dich.id())
                .filter(m -> !review.contains(new MonThayDoi(m.ky(), m.mon(), true))).toList();
        lop.dangKyMon(id, monChung);
        for (var item : review) mon.yeuCauDoiChieu(id, item.termId(), item.subjectId());
        int tuKy = mon.kyDauTienBiAnhHuong(Math.toIntExact(dich.nam()), req.starts());
        dao.danhDauTongHopCu(id, tuKy, true);

        var ketQua = new ChuyenLop(id, truoc, sau, review);
        lop.ghiNhatKy(actor, "LICH_SU_XEP_LOP", cu.membershipId(), "UPDATE",
                json.writeValueAsString(Map.of("before", cu, "after", truoc, "reason", sau.reason())));
        lop.ghiNhatKy(actor, "LICH_SU_XEP_LOP", maMoi, "CREATE", json.writeValueAsString(ketQua));
        lop.luuKetQua(actor, ROUTE, key, hash, json.writeValueAsString(ketQua));
        return ketQua;
    }

    private Lop kiemTraLop(ChuyenLopRequest req, List<Long> haiLop) {
        if (req.fromClassId().equals(req.toClassId())) {
            throw new LoiNamHoc(422, "SAME_CLASS", "toClassId", "Lớp đích trùng lớp nguồn");
        }
        // Khóa theo thứ tự năm → lớp → hồ sơ như khi phân lớp đầu cấp.
        var banDau = hoSo(req.studentYearId(), false);
        var nam = hocKy.timKhoangNgayNamHoc(banDau.yearId(), true).orElseThrow(() ->
                new LoiNamHoc(404, "YEAR_NOT_FOUND", "studentYearId", "Không tìm thấy năm học"));
        var ds = lop.lop(haiLop, true);
        var hs = hoSo(req.studentYearId(), true);
        if (!hs.equals(banDau) || !"ACTIVE".equals(hs.status())) {
            throw new LoiNamHoc(409, "INVALID_STUDENT_YEAR", "studentYearId", "Hồ sơ đã thay đổi hoặc không hoạt động");
        }
        Lop nguon = ds.get(req.fromClassId());
        Lop dich = ds.get(req.toClassId());
        if (nguon == null || nguon.nam() != hs.yearId()) {
            throw new LoiNamHoc(422, "INVALID_SOURCE", "fromClassId", "Lớp nguồn không thuộc năm của hồ sơ");
        }
        if (dich == null || dich.nam() != hs.yearId() || dich.khoi() != nguon.khoi()) {
            throw new LoiNamHoc(422, "INVALID_TARGET", "toClassId", "Chọn lớp cùng năm và cùng khối");
        }
        if (req.starts().isBefore(nam.batDau()) || req.starts().isAfter(nam.ketThuc())) {
            throw new LoiNamHoc(422, "OUTSIDE_YEAR", "starts", "Ngày chuyển phải nằm trong năm học");
        }
        var siSo = lop.siSoCaoNhat(List.of(dich.id()), req.starts(), nam.ketThuc());
        if (siSo.getOrDefault(dich.id(), 0) >= dich.sucChua()) {
            throw new LoiNamHoc(409, "CLASS_FULL", "toClassId", "Lớp đích không còn chỗ trong khoảng chuyển");
        }
        return dich;
    }

    private HoSoHocSinhDao.HoSoNam hoSo(long id, boolean khoa) {
        return dao.hoSoNam(id, khoa).orElseThrow(() ->
                new LoiNamHoc(404, "STUDENT_YEAR_NOT_FOUND", "studentYearId", "Không tìm thấy hồ sơ năm"));
    }

    private QuaTrinh kiemTraLichSu(ChuyenLopRequest req) {
        var lichSu = dao.khoaLichSu(req.studentYearId());
        if (lichSu.isEmpty() || lichSu.getLast().ends() != null || lichSu.getLast().classId() != req.fromClassId()) {
            throw new LoiNamHoc(409, "SOURCE_CHANGED", "fromClassId", "Học sinh không còn thuộc lớp nguồn");
        }
        var cu = lichSu.getLast();
        if (cu.version() != req.version()) throw HoSoHocSinhServiceImpl.loiPhienBan("version");
        if (!req.starts().isAfter(cu.starts())) {
            throw new LoiNamHoc(422, "INVALID_INTERVAL", "starts", "Ngày chuyển phải sau ngày vào lớp hiện tại");
        }
        var xungDot = dao.timDiemDanhXungDot(req.studentYearId(), req.toClassId(), req.starts());
        if (xungDot.isPresent()) {
            var diemDanh = xungDot.get();
            throw new LoiNamHoc(409, "ATTENDANCE_CONFLICT", "starts",
                    "Xung đột điểm danh #" + diemDanh.id() + " ngày " + diemDanh.ngay() + " buổi " + diemDanh.buoi());
        }
        return cu;
    }

    private record MonTheoKy(long ky, long mon) {}

    static List<MonThayDoi> monKhacNhau(List<Mon> haiLop, long lopDich) {
        Set<MonTheoKy> nguon = new LinkedHashSet<>();
        Set<MonTheoKy> dich = new LinkedHashSet<>();
        for (Mon m : haiLop) {
            var khoa = new MonTheoKy(m.ky(), m.mon());
            if (m.lop() == lopDich) dich.add(khoa);
            else nguon.add(khoa);
        }
        List<MonThayDoi> ketQua = new ArrayList<>();
        for (var m : nguon) {
            if (!dich.contains(m)) ketQua.add(new MonThayDoi(m.ky(), m.mon(), false));
        }
        for (var m : dich) {
            if (!nguon.contains(m)) ketQua.add(new MonThayDoi(m.ky(), m.mon(), true));
        }
        return ketQua;
    }

    private String maBam(ChuyenLopRequest request) {
        try {
            var sha = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(sha.digest(json.writeValueAsBytes(request)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
