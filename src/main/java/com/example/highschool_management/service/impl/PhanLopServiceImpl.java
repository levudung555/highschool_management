package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.HocKyDao;
import com.example.highschool_management.dao.PhanLopDao;
import com.example.highschool_management.dao.PhanLopDao.Mon;
import com.example.highschool_management.dto.request.CapNhatDiemRequest;
import com.example.highschool_management.dto.request.PhanLopRequest;
import com.example.highschool_management.dto.response.PhanLopResponse;
import com.example.highschool_management.dto.response.PhanLopResponse.KetQua;
import com.example.highschool_management.dto.response.PhanLopResponse.ThanhVien;
import com.example.highschool_management.exception.LoiNamHoc;
import com.example.highschool_management.service.PhanLopService;
import com.example.highschool_management.service.NamHocWriteGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('OFFICE')")
public class PhanLopServiceImpl implements PhanLopService {
    private static final String ROUTE = "/api/v1/placements";
    private final PhanLopDao dao;
    private final HocKyDao hocKyDao;
    private final ObjectMapper json;
    private final NamHocWriteGuard namHocWriteGuard;

    @Value("${jwt.signer-key}")
    private String khoaKy;

    private record KeHoach(PhanLopResponse banXem, Map<Long, List<Mon>> monTheoLop) {}

    @Override
    @Transactional
    public void capNhatDiem(long id, CapNhatDiemRequest request, String user) {
        long actor = giaoVu(user, true);
        namHocWriteGuard.kiemTraHoSoNam(id);
        var hs = dao.hoSo(List.of(id), true).get(id);
        if (hs == null || !hs.daTiepNhan() || hs.daXepLop()) {
            throw new LoiNamHoc(409, "NOT_WAITING", "studentYearId", "Chỉ sửa điểm cho hồ sơ đang chờ phân lớp");
        }
        if (hs.phienBan() != request.phienBan()) {
            throw new LoiNamHoc(409, "STALE_VERSION", "phienBan", "Tải lại hồ sơ trước khi sửa điểm");
        }
        dao.capNhatDiem(id, request.diemTuyenSinh());
        dao.ghiNhatKy(actor, "HO_SO_HOC_SINH_THEO_NAM", id, "UPDATE",
                json.writeValueAsString(Map.of("diemTuyenSinh", request.diemTuyenSinh(), "phienBanCu", hs.phienBan())));
    }

    @Override
    @Transactional(readOnly = true)
    public PhanLopResponse xemTruoc(PhanLopRequest request, String user) {
        return lapKeHoach(request, giaoVu(user, false), false).banXem();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public KetQua xacNhan(PhanLopRequest request, String key, String user) {
        namHocWriteGuard.kiemTraNamHoc(request.yearId());
        if (key == null || key.isBlank() || key.length() > 255) {
            throw new LoiNamHoc(422, "INVALID_KEY", "Idempotency-Key", "Cần khóa yêu cầu từ 1 đến 255 ký tự");
        }
        // Khóa tài khoản trước khi kiểm tra key để hai lần bấm cùng lúc chỉ ghi một lần.
        long actor = giaoVu(user, true);
        String maBam = ky("confirm", request);
        var cu = dao.ketQuaCu(actor, ROUTE, key);
        if (cu.isPresent()) {
            if (!maBam.equals(cu.get().maBam())) {
                throw new LoiNamHoc(409, "KEY_REUSED", "Idempotency-Key", "Khóa đã dùng cho nội dung khác");
            }
            return json.readValue(cu.get().phanHoi(), KetQua.class);
        }

        KeHoach keHoach = lapKeHoach(request, actor, true);
        if (!keHoach.banXem().previewToken().equals(request.previewToken())) {
            throw new LoiNamHoc(409, "STALE_PREVIEW", "previewToken", "Hãy xem trước lại và xác nhận đúng phương án");
        }
        var ids = new ArrayList<Long>();
        for (var dong : keHoach.banXem().items()) {
            long id = dao.xepLop(dong.studentYearId(), dong.classId(), request.starts(), "Phân lớp đầu cấp");
            dao.dangKyMon(dong.studentYearId(), keHoach.monTheoLop().getOrDefault(dong.classId(), List.of()));
            dao.ghiNhatKy(actor, "LICH_SU_XEP_LOP", id, "CREATE", json.writeValueAsString(Map.of(
                    "studentYearId", dong.studentYearId(), "classId", dong.classId(), "starts", request.starts())));
            ids.add(id);
        }
        KetQua ketQua = new KetQua(ids);
        dao.luuKetQua(actor, ROUTE, key, maBam, json.writeValueAsString(ketQua));
        return ketQua;
    }

    private KeHoach lapKeHoach(PhanLopRequest req, long actor, boolean khoa) {
        if ((req.classId() != null) == req.tuDong() || (req.tuDong() && req.classIds().isEmpty())) {
            throw new LoiNamHoc(422, "INVALID_CLASSES", "classIds",
                    "Chọn classId thủ công hoặc classIds theo thứ tự. Nếu chưa có lớp, hãy tạo ở UC01.");
        }
        // Mọi lần xác nhận cùng năm lấy khóa theo cùng thứ tự: năm, lớp, hồ sơ.
        var nam = hocKyDao.timKhoangNgayNamHoc(req.yearId(), khoa)
                .orElseThrow(() -> new LoiNamHoc(404, "YEAR_NOT_FOUND", "yearId", "Không tìm thấy năm học"));
        namHocWriteGuard.kiemTraNamHoc(req.yearId());
        kiemTraNgay(req.starts(), nam, "starts");
        List<Long> ids = req.tuDong() ? req.classIds() : List.of(req.classId());
        var lop = dao.lop(ids, khoa);
        var hs = dao.hoSo(req.studentYearIds(), khoa);
        var siSo = dao.siSoCaoNhat(ids, req.starts(), nam.ketThuc());
        var mon = dao.monHoc(ids, req.starts());
        var monTheoLop = mon.stream().collect(Collectors.groupingBy(Mon::lop));
        var items = PhuongAnPhanLop.chiaLop(req, ids, lop, siSo, hs, monTheoLop);

        // Ký dữ liệu theo thứ tự đầu vào để thay đổi điểm, chỗ trống hoặc môn đều làm mất hiệu lực.
        String token = ky("preview", actor, req.yearId(), nam, req.starts(), req.tuDong(),
                ids.stream().map(lop::get).toList(), new TreeMap<>(siSo),
                req.studentYearIds().stream().map(hs::get).toList(), mon, items);
        return new KeHoach(new PhanLopResponse(req.starts(), items, token), monTheoLop);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ThanhVien> danhSachLop(long classId, LocalDate asOf, String user) {
        giaoVu(user, false);
        var lop = dao.lop(List.of(classId), false).get(classId);
        if (lop == null) {
            throw new LoiNamHoc(404, "CLASS_NOT_FOUND", "classId", "Không tìm thấy lớp");
        }
        var nam = hocKyDao.timKhoangNgayNamHoc(Math.toIntExact(lop.nam()), false).orElseThrow();
        kiemTraNgay(asOf, nam, "asOf");
        return dao.danhSachLop(classId, asOf);
    }

    private void kiemTraNgay(LocalDate ngay, HocKyDao.KhoangNgayNamHoc nam, String field) {
        if (ngay.isBefore(nam.batDau()) || ngay.isAfter(nam.ketThuc())) {
            throw new LoiNamHoc(422, "DATE_OUTSIDE_YEAR", field, "Ngày phải nằm trong năm học");
        }
    }

    private long giaoVu(String user, boolean khoa) {
        return dao.giaoVu(user, khoa).orElseThrow(() ->
                new LoiNamHoc(403, "FORBIDDEN", "taiKhoan", "Cần tài khoản giáo vụ đang hoạt động"));
    }

    private String ky(Object... data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(khoaKy.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(json.writeValueAsBytes(data)));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Không thể ký phương án phân lớp", ex);
        }
    }
}
