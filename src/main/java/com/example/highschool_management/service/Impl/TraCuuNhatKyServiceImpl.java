package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.DiemDanhDao;
import com.example.highschool_management.dao.TraCuuNhatKyDao;
import com.example.highschool_management.dao.TraCuuNhatKyDao.PhamVi;
import com.example.highschool_management.dto.request.LocNhatKy;
import com.example.highschool_management.dto.response.NhatKyResponse;
import com.example.highschool_management.dto.response.ThongKeDiemDanh;
import com.example.highschool_management.exception.LoiNamHoc;
import com.example.highschool_management.service.TraCuuNhatKyService;
import com.example.highschool_management.dao.TaiKhoanDao;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import java.util.*;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','OFFICE','TEACHER')")
@Transactional(readOnly = true)
public class TraCuuNhatKyServiceImpl implements TraCuuNhatKyService {
    private final TraCuuNhatKyDao dao;
    private final TaiKhoanDao taiKhoan;
    private final ObjectMapper mapper;
    private final DiemDanhDao diemDanh;

    private PhamVi phamVi(String user) {
        var tk = taiKhoan.findByTenDangNhap(user)
                .filter(t -> Boolean.TRUE.equals(t.getDangHoatDong()))
                .orElseThrow(() -> new AccessDeniedException("Tài khoản không hoạt động"));
        return new PhamVi(tk.getMaDinhDanh(), "ADMIN".equals(tk.getVaiTro()));
    }

    @Override
    public NhatKyResponse tim(String user, LocNhatKy f) {
        if (f.from() != null && f.to() != null && f.from().isAfter(f.to())) {
            throw new LoiNamHoc(422, "INVALID_RANGE", "to", "Ngày kết thúc phải từ ngày bắt đầu trở đi");
        }
        return dao.tim(phamVi(user), f);
    }

    @Override
    public NhatKyResponse.ChiTiet chiTiet(String user, long id) {
        var scope = phamVi(user);
        var row = dao.chiTiet(scope, id).orElseThrow(() ->
                new LoiNamHoc(404, "LOG_NOT_FOUND", "id", "Không tìm thấy nhật ký trong phạm vi được xem"));
        var entry = row.entry();
        Object changes = locDuLieu(mapper.readValue(row.json(), Object.class));
        if ("BUOI_DIEM_DANH".equals(entry.entity())
                && ("CREATE".equals(entry.action()) || "UPDATE".equals(entry.action()))
                && changes instanceof Map<?, ?> fields && !fields.containsKey("attendanceSummary")
                && fields.get("studentYearId") instanceof Number studentId) {
            changes = boSungPhieuHienTai(user, scope, entry.objectKey(), studentId.longValue(), fields);
        }
        return new NhatKyResponse.ChiTiet(entry, changes);
    }

    // Nhật ký cũ chỉ ghi một học sinh. Chỉ bổ sung phiếu hiện tại nếu còn quyền xem lớp.
    private Map<?, ?> boSungPhieuHienTai(String user, PhamVi scope, String key, long hoSo, Map<?, ?> fields) {
        long maBuoi;
        try {
            maBuoi = Long.parseLong(key);
        } catch (NumberFormatException ex) {
            return fields;
        }
        var buoi = dao.timBuoiDiemDanh(maBuoi).orElse(null);
        if (buoi == null) return fields;
        if (!scope.admin()) {
            var ky = diemDanh.timHocKy(buoi.classId(), buoi.day(), false);
            if (ky.isEmpty() || diemDanh.timGiaoVienChuNhiem(user, buoi.classId(), ky.get().id(), false).isEmpty()) {
                return fields;
            }
        }
        var ds = diemDanh.docPhieu(buoi.classId(), buoi.day(), maBuoi);
        var hs = ds.stream().filter(dong -> dong.studentYearId() == hoSo).findFirst().orElse(null);
        if (hs == null) return fields;
        var result = new LinkedHashMap<String, Object>();
        fields.forEach((k, v) -> result.put(k.toString(), v));
        result.put("studentName", hs.name());
        result.put("studentCode", hs.code());
        result.put("currentAttendance", true);
        result.put("attendanceSummary", ThongKeDiemDanh.tuPhieu(buoi.className(), buoi.day(), buoi.shift(), ds));
        return result;
    }

    // Loại thông tin xác thực kể cả trong các bản ghi cũ có cấu trúc lồng nhau.
    private Object locDuLieu(Object value) {
        if (value instanceof List<?> list) return list.stream().map(this::locDuLieu).toList();
        if (!(value instanceof Map<?, ?> fields)) return value;
        Map<String, Object> safe = new LinkedHashMap<>();
        fields.forEach((key, item) -> {
            String name = key.toString().toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
            if (!name.matches(".*(password|matkhau|token|secret|authorization|cookie|apikey).*")) {
                safe.put(key.toString(), locDuLieu(item));
            }
        });
        return safe;
    }
}
