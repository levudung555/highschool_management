package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.DiemDanhDao;
import com.example.highschool_management.dao.HoSoHocSinhDao;
import com.example.highschool_management.dao.PhanLopDao;
import com.example.highschool_management.dto.request.DiemDanhRequest;
import com.example.highschool_management.dto.request.KhoaDiemDanhRequest;
import com.example.highschool_management.dto.response.KhoaDiemDanhResponse;
import com.example.highschool_management.dto.response.PhieuDiemDanhResponse;
import com.example.highschool_management.dto.response.ThongKeDiemDanh;
import com.example.highschool_management.exception.LoiNamHoc;
import com.example.highschool_management.service.DiemDanhService;
import com.example.highschool_management.service.NamHocWriteGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('TEACHER')")
public class DiemDanhServiceImpl implements DiemDanhService {
    private final DiemDanhDao dao;
    private final HoSoHocSinhDao hoSoDao;
    private final PhanLopDao phanLopDao;
    private final ObjectMapper json;
    private final Clock dongHo;
    private final NamHocWriteGuard namHocWriteGuard;

    private record PhamVi(long taiKhoan, DiemDanhDao.HocKy ky, DiemDanhDao.Buoi buoi) {}
    private record ThayDoi(long studentYearId, String studentName, String studentCode,
                           String before, String after, int version, ThongKeDiemDanh attendanceSummary) {}

    @Override
    @Transactional(readOnly = true)
    public PhieuDiemDanhResponse xem(long classId, LocalDate day, String shift, String user) {
        var phamVi = kiemTraPhamVi(classId, day, shift, user, false);
        return docPhieu(classId, day, shift, phamVi);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PhieuDiemDanhResponse luu(DiemDanhRequest request, String user) {
        // Đọc lại phân công, buổi và thành viên theo ngày vì học sinh có thể vừa chuyển lớp.
        var phamVi = kiemTraPhamVi(request.classId(), request.day(), request.shift(), user, true);
        // Kiểm tra sau khi khóa dòng buổi để không dùng quyền đã bị giáo vụ thu hồi.
        LocalDate homNay = LocalDate.now(dongHo);
        if (request.day().isAfter(homNay)) {
            throw new LoiNamHoc(422, "FUTURE_ATTENDANCE_DATE", "day", "Không thể điểm danh ngày tương lai");
        }
        if (chiDuocXem(request.day(), phamVi.buoi(), homNay)) {
            throw new LoiNamHoc(409, "ATTENDANCE_LOCKED", "day",
                    "Buổi đã khóa. Cần giáo vụ mở khóa để điểm danh bổ sung hoặc chỉnh sửa");
        }
        var phieu = docPhieu(request.classId(), request.day(), request.shift(), phamVi);
        var hienTai = kiemTraCacDong(request, phieu);
        var daSua = new ArrayList<DiemDanhRequest.Dong>();

        // Chỉ xử lý các dòng gửi lên. Dòng bỏ qua hoặc giữ nguyên không làm cũ tổng hợp.
        for (int i = 0; i < request.items().size(); i++) {
            var dong = request.items().get(i);
            var cu = hienTai.get(dong.studentYearId());
            if (dong.status().equals(cu.status())) {
                continue;
            }
            ghiKetQua(phieu.sessionId(), dong, i);
            hoSoDao.danhDauTongHopCu(dong.studentYearId(), phamVi.ky().thuTu(), false);
            daSua.add(dong);
        }
        if (daSua.isEmpty()) return phieu;

        // Tất cả nhật ký của cùng lần lưu dùng kết quả sau khi đã ghi đủ các dòng.
        var ketQua = docPhieu(request.classId(), request.day(), request.shift(), phamVi);
        var lop = phanLopDao.lop(List.of(phieu.classId()), false).get(phieu.classId());
        var thongKe = ThongKeDiemDanh.tuPhieu(lop == null ? null : lop.ten(),
                ketQua.day(), ketQua.shift(), ketQua.items());
        for (var dong : daSua) {
            var cu = hienTai.get(dong.studentYearId());
            var thayDoi = new ThayDoi(dong.studentYearId(), cu.name(), cu.code(),
                    cu.status(), dong.status(), cu.version() + 1, thongKe);
            phanLopDao.ghiNhatKy(phamVi.taiKhoan(), "BUOI_DIEM_DANH", phieu.sessionId(),
                    cu.version() == 0 ? "CREATE" : "UPDATE", json.writeValueAsString(thayDoi));
        }
        return ketQua;
    }

    private PhamVi kiemTraPhamVi(long lop, LocalDate ngay, String buoi, String user, boolean khoa) {
        if (lop <= 0) {
            throw new LoiNamHoc(422, "INVALID_CLASS", "classId", "Mã lớp phải là số dương");
        }
        if (!"AM".equals(buoi) && !"PM".equals(buoi)) {
            throw new LoiNamHoc(422, "INVALID_SHIFT", "shift", "Chọn AM hoặc PM");
        }
        var ky = dao.timHocKy(lop, ngay, khoa).orElseThrow(() -> {
            if (phanLopDao.lop(List.of(lop), false).isEmpty()) {
                return new LoiNamHoc(404, "CLASS_NOT_FOUND", "classId", "Không tìm thấy lớp");
            }
            return new LoiNamHoc(422, "DATE_OUTSIDE_TERM", "day", "Ngày chọn nằm ngoài học kỳ của lớp");
        });
        if (khoa) {
            namHocWriteGuard.kiemTraHocKy(ky.id());
        }
        long actor = dao.timGiaoVienChuNhiem(user, lop, ky.id(), khoa).orElseThrow(() ->
                new LoiNamHoc(403, "FORBIDDEN", "classId", "Cần giáo viên chủ nhiệm đang hoạt động của lớp trong kỳ"));
        return new PhamVi(actor, ky, timBuoi(lop, ngay, buoi, khoa));
    }

    private PhieuDiemDanhResponse docPhieu(long lop, LocalDate ngay, String buoi, PhamVi phamVi) {
        var lich = phamVi.buoi();
        return new PhieuDiemDanhResponse(lop, phamVi.ky().id(), lich.id(), ngay, buoi,
                lich.tinhChuyenCan(), chiDuocXem(ngay, lich, LocalDate.now(dongHo)),
                dao.docPhieu(lop, ngay, lich.id()));
    }

    private DiemDanhDao.Buoi timBuoi(long lop, LocalDate ngay, String buoi, boolean khoa) {
        return dao.timBuoi(lop, ngay, buoi, khoa).orElseThrow(() ->
                new LoiNamHoc(404, "SESSION_NOT_FOUND", "shift", "Lớp chưa có buổi này trong kế hoạch điểm danh"));
    }

    private boolean chiDuocXem(LocalDate ngay, DiemDanhDao.Buoi buoi, LocalDate homNay) {
        // Qua nửa đêm Việt Nam, ngày cấp quyền không còn trùng hôm nay.
        if (ngay.isBefore(homNay)) {
            return !homNay.equals(buoi.ngayMoKhoa());
        }
        return ngay.isAfter(homNay);
    }

    @Override
    @PreAuthorize("hasRole('OFFICE')")
    @Transactional(readOnly = true)
    public KhoaDiemDanhResponse xemKhoa(long classId, LocalDate day, String shift, String user) {
        giaoVu(user, false);
        if (classId <= 0 || (!"AM".equals(shift) && !"PM".equals(shift))) {
            throw new LoiNamHoc(422, "INVALID_INPUT", classId <= 0 ? "classId" : "shift",
                    "Chọn mã lớp dương và buổi AM hoặc PM");
        }
        var buoi = timBuoi(classId, day, shift, false);
        return thongTinKhoa(classId, day, shift, buoi, LocalDate.now(dongHo));
    }

    @Override
    @PreAuthorize("hasRole('OFFICE')")
    @Transactional
    public KhoaDiemDanhResponse capNhatKhoa(KhoaDiemDanhRequest request, String user) {
        long actor = giaoVu(user, true);
        var ky = dao.timHocKy(request.classId(), request.day(), true).orElseThrow(() ->
                new LoiNamHoc(422, "DATE_OUTSIDE_TERM", "day", "Ngày chọn nằm ngoài học kỳ của lớp"));
        namHocWriteGuard.kiemTraHocKy(ky.id());
        var buoi = timBuoi(request.classId(), request.day(), request.shift(), true);
        LocalDate homNay = LocalDate.now(dongHo);
        if (!request.day().isBefore(homNay)) {
            throw new LoiNamHoc(422, "PAST_SESSION_REQUIRED", "day", "Chỉ điều chỉnh khóa của buổi đã qua ngày");
        }
        if (buoi.phienBan() != request.version()) {
            throw loiPhienBanBuoi();
        }
        var truoc = thongTinKhoa(request.classId(), request.day(), request.shift(), buoi, homNay);
        if (truoc.locked() == request.locked()) {
            return truoc;
        }
        LocalDate ngayMo = request.locked() ? null : homNay;
        if (dao.capNhatKhoa(buoi.id(), ngayMo, request.version()) != 1) {
            throw loiPhienBanBuoi();
        }
        var sau = new KhoaDiemDanhResponse(buoi.id(), request.classId(), request.day(), request.shift(),
                request.locked(), ngayMo, buoi.phienBan() + 1);
        phanLopDao.ghiNhatKy(actor, "BUOI_DIEM_DANH", buoi.id(), request.locked() ? "LOCK" : "UNLOCK",
                json.writeValueAsString(Map.of("before", truoc, "after", sau, "reason", request.reason().strip())));
        return sau;
    }

    private long giaoVu(String user, boolean khoa) {
        return phanLopDao.giaoVu(user, khoa).orElseThrow(() ->
                new LoiNamHoc(403, "FORBIDDEN", "user", "Cần tài khoản giáo vụ đang hoạt động"));
    }

    private KhoaDiemDanhResponse thongTinKhoa(long lop, LocalDate ngay, String shift,
                                             DiemDanhDao.Buoi buoi, LocalDate homNay) {
        return new KhoaDiemDanhResponse(buoi.id(), lop, ngay, shift, chiDuocXem(ngay, buoi, homNay),
                buoi.ngayMoKhoa(), buoi.phienBan());
    }

    private LoiNamHoc loiPhienBanBuoi() {
        return new LoiNamHoc(409, "STALE_VERSION", "version", "Hãy tải lại trạng thái khóa của buổi");
    }

    private Map<Long, PhieuDiemDanhResponse.Dong> kiemTraCacDong(
            DiemDanhRequest request, PhieuDiemDanhResponse phieu) {
        Map<Long, PhieuDiemDanhResponse.Dong> hienTai = new HashMap<>();
        for (var hs : phieu.items()) {
            hienTai.put(hs.studentYearId(), hs);
        }
        var daGui = new HashSet<Long>();
        for (int i = 0; i < request.items().size(); i++) {
            var dong = request.items().get(i);
            String field = "items[" + i + "].studentYearId";
            if (!daGui.add(dong.studentYearId())) {
                throw new LoiNamHoc(422, "DUPLICATE_STUDENT", field, "Học sinh bị lặp trong phiếu");
            }
            var cu = hienTai.get(dong.studentYearId());
            if (cu == null) {
                throw new LoiNamHoc(422, "NOT_IN_CLASS", field, "Học sinh không thuộc lớp vào ngày điểm danh");
            }
            if (cu.version() != dong.version()) {
                throw loiPhienBan(i);
            }
        }
        return hienTai;
    }

    private void ghiKetQua(long maBuoi, DiemDanhRequest.Dong dong, int i) {
        if (dong.version() == 0) {
            try {
                dao.them(maBuoi, dong.studentYearId(), dong.status());
            } catch (DuplicateKeyException ex) {
                throw loiPhienBan(i);
            }
        } else if (dao.sua(maBuoi, dong.studentYearId(), dong.status(), dong.version()) != 1) {
            throw loiPhienBan(i);
        }
    }

    private LoiNamHoc loiPhienBan(int i) {
        return new LoiNamHoc(409, "STALE_VERSION", "items[" + i + "].version",
                "Kết quả đã thay đổi. Hãy tải lại phiếu trước khi lưu");
    }
}
