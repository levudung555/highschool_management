package com.example.highschool_management.service.impl;

import static com.example.highschool_management.dto.response.TongHopResponses.*;

import com.example.highschool_management.dao.NhatKyThayDoiDao;
import com.example.highschool_management.dao.TaiKhoanDao;
import com.example.highschool_management.dao.TongHopRepository;
import com.example.highschool_management.dto.request.ChotTongHopRequest;
import com.example.highschool_management.dto.request.TaoDanhGiaLaiRequest;
import com.example.highschool_management.dto.request.XemTruocTongHopRequest;
import com.example.highschool_management.dto.response.TongHopResponses;
import com.example.highschool_management.enums.*;
import com.example.highschool_management.exception.AppException;
import com.example.highschool_management.exception.ErrorCode;
import com.example.highschool_management.model.TaiKhoan;
import com.example.highschool_management.service.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class TongHopServiceImpl implements TongHopService {
    private final TongHopRepository repository;
    private final TongHopStudentCalculator studentCalculator;
    private final TaiKhoanDao taiKhoanDao;
    private final NhatKyThayDoiDao nhatKy;
    private final PreviewTokenSigner tokenService;
    private final ObjectMapper mapper;
    private final NamHocWriteGuard namHocWriteGuard;

    @Override
    @Transactional
    public XemTruoc xemTruoc(XemTruocTongHopRequest request) {
        namHocWriteGuard.kiemTraLop(request.getMaLop());
        TongHopResponses.XemTruoc result =
                tinhToan(request.getMaLop(), request.getGiaiDoanTongHop(), true).response;
        return result;
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public Chot chot(ChotTongHopRequest request, String idempotencyKey) {
        namHocWriteGuard.kiemTraLop(request.getMaLop());
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 200)
            throw new AppException(ErrorCode.INVALID_KEY);
        String path = "/api/v1/tong-hop/chot";
        repository.khoaYeuCau(tenDangNhap(), path, idempotencyKey);
        long account = maTaiKhoan();
        String bodyHash =
                hash(
                        request.getMaLop()
                                + "|"
                                + request.getGiaiDoanTongHop()
                                + "|"
                                + request.getPreviewToken());
        Optional<Map<String, Object>> prior = repository.timYeuCau(account, path, idempotencyKey);
        if (prior.isPresent()) {
            if (!bodyHash.equals(str(prior.get().get("ma_bam_noi_dung_yeu_cau"))))
                throw new AppException(ErrorCode.XUNG_DOT_YEU_CAU);
            try {
                return mapper.readValue(str(prior.get().get("noi_dung_phan_hoi")), Chot.class);
            } catch (Exception e) {
                throw new IllegalStateException("Không thể đọc kết quả chống lặp", e);
            }
        }
        TinhToan t = tinhToan(request.getMaLop(), request.getGiaiDoanTongHop(), false);
        if (!tokenService.hopLe(
                request.getPreviewToken(),
                request.getMaLop(),
                request.getGiaiDoanTongHop().name(),
                t.source))
            throw new AppException(
                    tokenService.dungChuKyVaPhamVi(
                                    request.getPreviewToken(),
                                    request.getMaLop(),
                                    request.getGiaiDoanTongHop().name())
                            ? ErrorCode.DU_LIEU_NGUON_DA_THAY_DOI
                            : ErrorCode.PREVIEW_TOKEN_KHONG_HOP_LE);
        if (t.response.previewToken() == null)
            throw new AppException(ErrorCode.THIEU_DU_LIEU_TONG_HOP);
        if (!t.response.duocChot()) throw new AppException(ErrorCode.THIEU_DU_LIEU_TONG_HOP);
        List<KetQuaChot> saved = new ArrayList<>();
        for (InternalStudent student : t.students) {
            if (request.getGiaiDoanTongHop() == GiaiDoanTongHop.YEAR
                    && repository.daKetChuyen(student.id()))
                throw new AppException(ErrorCode.NAM_HOC_DA_KET_CHUYEN);
            repository.khoaHoSo(student.id());
            repository.chuyenFinalThanhStale(student.id(), request.getGiaiDoanTongHop().name());
            int lan =
                    repository.lanTongHopKeTiep(student.id(), request.getGiaiDoanTongHop().name());
            String snapshot = serialize(student.snapshot());
            long id =
                    repository.luuTongHop(
                            student.id(),
                            request.getMaLop(),
                            request.getGiaiDoanTongHop().name(),
                            lan,
                            "FINAL",
                            snapshot,
                            request.getGiaiDoanTongHop() == GiaiDoanTongHop.YEAR
                                            && student.response().quyetDinh() != null
                                    ? student.response().quyetDinh().name()
                                    : null);
            saved.add(
                    new KetQuaChot(
                            id,
                            student.id(),
                            lan,
                            1,
                            TrangThaiTongHop.FINAL,
                            request.getGiaiDoanTongHop() == GiaiDoanTongHop.YEAR
                                    ? student.response().quyetDinh()
                                    : null));
            nhatKy.ghi(
                    account,
                    Instant.now(),
                    "KET_QUA_TONG_HOP",
                    Long.toString(id),
                    "CHOT",
                    serialize(
                            Map.of(
                                    "ma_ho_so_hoc_sinh_theo_nam",
                                    student.id(),
                                    "giai_doan_tong_hop",
                                    request.getGiaiDoanTongHop(),
                                    "lan_tong_hop",
                                    lan)));
        }
        Chot response =
                new Chot(request.getMaLop(), request.getGiaiDoanTongHop(), saved.size(), saved);
        repository.ghiYeuCau(account, path, idempotencyKey, bodyHash, serialize(response));
        return response;
    }

    @Override
    @Transactional
    public DanhGiaLai taoDanhGiaLai(TaoDanhGiaLaiRequest request) {
        namHocWriteGuard.kiemTraHoSoNam(request.getMaHoSoHocSinhTheoNam());
        long account = maTaiKhoan();
        Map<String, Object> prof =
                repository
                        .layHoSo(request.getMaHoSoHocSinhTheoNam())
                        .orElseThrow(() -> new AppException(ErrorCode.KHONG_TIM_THAY_HOC_SINH));
        if (!"ACTIVE".equals(str(prof.get("trang_thai"))))
            throw new AppException(ErrorCode.DANH_GIA_LAI_KHONG_HOP_LE);
        String type = request.getLoai().name();
        Long subject = request.getMaMonHoc();
        if ((request.getLoai() == LoaiDanhGiaLai.SUBJECT && subject == null)
                || (request.getLoai() == LoaiDanhGiaLai.CONDUCT && subject != null)
                || (request.getLoai() == LoaiDanhGiaLai.SPECIAL))
            throw new AppException(ErrorCode.DANH_GIA_LAI_KHONG_HOP_LE);
        if (repository.daKetChuyen(request.getMaHoSoHocSinhTheoNam()))
            throw new AppException(ErrorCode.NAM_HOC_DA_KET_CHUYEN);
        String snapshot =
                repository
                        .laySnapshotYearMoiNhat(request.getMaHoSoHocSinhTheoNam())
                        .orElseThrow(() -> new AppException(ErrorCode.DANH_GIA_LAI_KHONG_HOP_LE));
        boolean withinScope = false;
        try {
            var root = mapper.readTree(snapshot);
            if (request.getLoai() == LoaiDanhGiaLai.CONDUCT) {
                withinScope =
                        root.get("muc_ren_luyen_hk1") != null
                                && root.get("muc_ren_luyen_hk2") != null
                                && !root.get("muc_ren_luyen_hk1").isNull()
                                && !root.get("muc_ren_luyen_hk2").isNull();
            } else if (request.getLoai() == LoaiDanhGiaLai.SUBJECT) {
                var courses = root.get("danh_sach_mon_hoc");
                if (courses != null && courses.isArray()) {
                    for (var course : courses) {
                        if (course.get("ma_mon_hoc") != null
                                && course.get("ma_mon_hoc").longValue() == subject
                                && "ACTIVE".equals(textNode(course.get("trang_thai_hoc_mon")))) {
                            withinScope = true;
                        }
                    }
                }
            }
        } catch (Exception exception) {
            throw new AppException(ErrorCode.DANH_GIA_LAI_KHONG_HOP_LE);
        }
        if (!withinScope) throw new AppException(ErrorCode.DANH_GIA_LAI_KHONG_HOP_LE);
        String value = request.getGiaTriDanhGia().trim();
        if (request.getLoai() == LoaiDanhGiaLai.CONDUCT
                && !Set.of("T", "K", "D", "CD").contains(value))
            throw new AppException(ErrorCode.DANH_GIA_LAI_KHONG_HOP_LE);
        if (request.getLoai() == LoaiDanhGiaLai.SUBJECT) {
            Map<String, Object> mon =
                    repository
                            .layMonTheoHoSoVaNam(request.getMaHoSoHocSinhTheoNam(), subject)
                            .orElseThrow(
                                    () -> new AppException(ErrorCode.DANH_GIA_LAI_KHONG_HOP_LE));
            String form = str(mon.get("hinh_thuc_danh_gia"));
            if ("NUMBER".equals(form)) {
                try {
                    BigDecimal v = new BigDecimal(value);
                    if (v.signum() < 0 || v.compareTo(BigDecimal.TEN) > 0 || v.scale() > 1)
                        throw new Exception();
                } catch (Exception e) {
                    throw new AppException(ErrorCode.DANH_GIA_LAI_KHONG_HOP_LE);
                }
            } else if (!Set.of("D", "CD").contains(value))
                throw new AppException(ErrorCode.DANH_GIA_LAI_KHONG_HOP_LE);
        }
        long id =
                repository.luuDanhGiaLai(
                        request.getMaHoSoHocSinhTheoNam(),
                        subject,
                        type,
                        value,
                        request.getCanCu().trim(),
                        account);
        repository.danhDauYearStale(request.getMaHoSoHocSinhTheoNam());
        nhatKy.ghi(
                account,
                Instant.now(),
                "HO_SO_DANH_GIA_LAI",
                Long.toString(id),
                "TAO",
                serialize(
                        Map.of(
                                "ma_ho_so_hoc_sinh_theo_nam",
                                request.getMaHoSoHocSinhTheoNam(),
                                "loai",
                                type,
                                "ma_mon_hoc",
                                subject == null ? "" : subject,
                                "gia_tri_danh_gia",
                                value)));
        return new DanhGiaLai(
                id,
                request.getMaHoSoHocSinhTheoNam(),
                subject,
                request.getLoai(),
                value,
                request.getCanCu().trim(),
                account,
                1);
    }

    private TinhToan tinhToan(long lop, GiaiDoanTongHop stage, boolean luuDraft) {
        Map<String, Object> scope =
                repository
                        .layPhamVi(lop)
                        .orElseThrow(() -> new AppException(ErrorCode.KHONG_TIM_THAY_LOP));
        Long hk1 = lng(scope.get("hk1")), hk2 = lng(scope.get("hk2"));
        if (hk1 == null || hk2 == null) throw new AppException(ErrorCode.THIEU_DU_LIEU_TONG_HOP);
        LocalDate ngayChot =
                date(
                        scope.get(
                                stage == GiaiDoanTongHop.HK1
                                        ? "hk1_ket_thuc"
                                        : stage == GiaiDoanTongHop.HK2
                                                ? "hk2_ket_thuc"
                                                : "nam_ket_thuc"));
        LocalDate ngayBatDau = date(scope.get("nam_bat_dau"));
        List<Map<String, Object>> roster =
                repository.layHocSinh(lop, lng(scope.get("ma_nam_hoc")), ngayChot);
        List<Long> ids = roster.stream().map(r -> lng(r.get("ma_ho_so"))).toList();
        List<Map<String, Object>> courses = repository.layMonVaDiem(ids, hk1, hk2, ngayChot);
        List<Map<String, Object>> conduct = repository.layRenLuyen(ids, hk1, hk2);
        List<Map<String, Object>> attendance =
                repository.layChuyenCan(ids, lng(scope.get("ma_nam_hoc")), ngayBatDau, ngayChot);
        List<Map<String, Object>> appeals = repository.layDanhGiaLai(ids);
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("lop", scope);
        source.put("hoc_sinh", roster);
        source.put("mon_va_diem", sortRows(courses));
        source.put("ren_luyen", sortRows(conduct));
        source.put("chuyen_can", sortRows(attendance));
        source.put("danh_gia_lai", sortRows(appeals));
        source.put("cong_thuc", "UC09-FORMULA-1.0");
        String previewToken = tokenService.tao(lop, stage.name(), source);
        Map<Long, List<Map<String, Object>>> courseByStudent = group(courses, "ma_ho_so");
        Map<Long, List<Map<String, Object>>> conductByStudent = group(conduct, "ma_ho_so");
        Map<Long, Map<String, Object>> attendanceByStudent =
                attendance.stream()
                        .collect(
                                Collectors.toMap(r -> lng(r.get("ma_ho_so")), r -> r, (a, b) -> a));
        Map<Long, List<Map<String, Object>>> appealsByStudent = group(appeals, "ma_ho_so");
        List<InternalStudent> built = new ArrayList<>();
        for (Map<String, Object> student : roster) {
            long id = lng(student.get("ma_ho_so"));
            InternalStudent item =
                    studentCalculator.buildStudent(
                            student,
                            scope,
                            stage,
                            hk1,
                            hk2,
                            courseByStudent.getOrDefault(id, List.of()),
                            conductByStudent.getOrDefault(id, List.of()),
                            attendanceByStudent.get(id),
                            appealsByStudent.getOrDefault(id, List.of()),
                            previewToken);
            built.add(item);
            if (luuDraft) {
                repository.khoaHoSo(id);
                int run = repository.lanTongHopKeTiep(id, stage.name());
                repository.luuTongHop(
                        id, lop, stage.name(), run, "DRAFT", serialize(item.snapshot()), null);
            }
        }
        int complete =
                (int)
                        built.stream()
                                .filter(s -> Boolean.TRUE.equals(s.response().duDuLieu()))
                                .count();
        boolean canCommit = !built.isEmpty() && complete == built.size();
        // A token is usable only when the whole class can be finalized.
        String usable = canCommit ? previewToken : null;
        List<HocSinh> out = built.stream().map(InternalStudent::response).toList();
        XemTruoc response =
                new XemTruoc(
                        lop,
                        str(scope.get("ten_lop")),
                        lng(scope.get("ma_nam_hoc")),
                        str(scope.get("nam_hoc")),
                        stage,
                        built.size(),
                        complete,
                        built.size() - complete,
                        canCommit,
                        usable,
                        out);
        return new TinhToan(response, built, source);
    }

    private long maTaiKhoan() {
        String username = tenDangNhap();
        TaiKhoan account =
                taiKhoanDao
                        .findByTenDangNhap(username)
                        .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
        return account.getMaDinhDanh();
    }

    private String tenDangNhap() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication instanceof JwtAuthenticationToken jwt
                ? jwt.getToken().getSubject()
                : authentication.getName();
    }

    private static String str(Object value) {
        return value == null ? null : value.toString();
    }

    private static String textNode(tools.jackson.databind.JsonNode node) {
        return node == null || node.isNull() ? null : node.asString();
    }

    private static Long lng(Object value) {
        return value == null ? null : ((Number) value).longValue();
    }

    private static int integer(Object value) {
        return value == null ? 0 : ((Number) value).intValue();
    }

    private static int number(Map<String, Object> values, String key) {
        return values == null ? 0 : integer(values.get(key));
    }

    private static LocalDate date(Object value) {
        if (value instanceof java.sql.Date sqlDate) return sqlDate.toLocalDate();
        if (value instanceof LocalDate localDate) return localDate;
        if (value instanceof java.sql.Timestamp timestamp)
            return timestamp.toLocalDateTime().toLocalDate();
        return LocalDate.parse(value.toString());
    }

    private String serialize(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw new IllegalStateException("Không thể tạo snapshot JSON", exception);
        }
    }

    private String hash(String value) {
        try {
            byte[] digest =
                    java.security.MessageDigest.getInstance("SHA-256")
                            .digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static List<Map<String, Object>> sortRows(List<Map<String, Object>> rows) {
        return rows.stream().sorted(Comparator.comparing(Object::toString)).toList();
    }

    private static Map<Long, List<Map<String, Object>>> group(
            List<Map<String, Object>> rows, String key) {
        return rows.stream()
                .collect(
                        Collectors.groupingBy(
                                row -> lng(row.get(key)), TreeMap::new, Collectors.toList()));
    }

    private record TinhToan(
            XemTruoc response, List<InternalStudent> students, Map<String, Object> source) {}
}
