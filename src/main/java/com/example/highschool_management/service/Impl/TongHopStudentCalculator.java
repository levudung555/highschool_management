package com.example.highschool_management.service.impl;

import static com.example.highschool_management.dto.response.TongHopResponses.*;

import com.example.highschool_management.enums.*;
import com.example.highschool_management.service.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Component;

@Component
public class TongHopStudentCalculator {
    private final TinhKetQuaMonHocCalculator tinhMon;
    private final TongHopTermCalculator termCalculator;
    private final XepMucHocTapCalculator xepHocTap;
    private final XetKetQuaCuoiNamCalculator xetCuoiNam;

    public TongHopStudentCalculator(
            TinhKetQuaMonHocCalculator tinhMon,
            TongHopTermCalculator termCalculator,
            XepMucHocTapCalculator xepHocTap,
            XetKetQuaCuoiNamCalculator xetCuoiNam) {
        this.tinhMon = tinhMon;
        this.termCalculator = termCalculator;
        this.xepHocTap = xepHocTap;
        this.xetCuoiNam = xetCuoiNam;
    }

    InternalStudent buildStudent(
            Map<String, Object> s,
            Map<String, Object> scope,
            GiaiDoanTongHop stage,
            long hk1,
            long hk2,
            List<Map<String, Object>> rows,
            List<Map<String, Object>> conductRows,
            Map<String, Object> attend,
            List<Map<String, Object>> appeals,
            String token) {
        long hs = lng(s.get("ma_ho_so"));
        List<Loi> errors = new ArrayList<>();
        Map<Long, Map<Long, CourseTerm>> grouped = new TreeMap<>();
        for (Map<String, Object> row : rows) {
            Long mon = lng(row.get("ma_mon_hoc"));
            if (mon == null) continue;
            long term = lng(row.get("ma_hoc_ky"));
            CourseTerm course =
                    grouped.computeIfAbsent(mon, k -> new TreeMap<>())
                            .computeIfAbsent(term, k -> new CourseTerm(row));
            if (row.get("ma_cot_diem") != null)
                course.columns.put(lng(row.get("ma_cot_diem")), row);
        }
        Map<Long, CourseResult> results = new TreeMap<>();
        for (var courseEntry : grouped.entrySet()) {
            Long mon = courseEntry.getKey();
            Map<Long, CourseTerm> terms = courseEntry.getValue();
            CourseTerm c1 = terms.get(hk1), c2 = terms.get(hk2);
            if (stage == GiaiDoanTongHop.YEAR && (c1 == null || c2 == null)) {
                errors.add(
                        err(
                                hs,
                                mon,
                                null,
                                c1 == null ? hk1 : hk2,
                                "THIEU_DANG_KY_MON",
                                "Không có đăng ký môn ở một học kỳ để đối chiếu cả năm"));
            }
            CourseTerm selected =
                    stage == GiaiDoanTongHop.HK1
                            ? c1
                            : stage == GiaiDoanTongHop.HK2 ? c2 : (c2 != null ? c2 : c1);
            if (selected == null) continue;
            String status = selected.text("trang_thai");
            String form = selected.text("hinh_thuc_danh_gia");
            CourseResult result = new CourseResult(mon, selected.text("ten_mon"), form, status);
            if ("KH".equals(status)) {
                result.duDuLieu = true;
                results.put(mon, result);
                continue;
            }
            if ("MG".equals(status)) {
                String maLoi =
                        selected.text("can_cu") == null
                                ? "MIEN_GIAM_CHUA_DU_CAN_CU"
                                : "MIEN_GIAM_CHUA_CO_QUY_TAC";
                errors.add(
                        err(
                                hs,
                                mon,
                                null,
                                null,
                                maLoi,
                                "Môn miễn giảm chưa có quy tắc xử lý kết quả được phê duyệt"));
                result.thieu.add("Mien giam can doi chieu");
                results.put(mon, result);
                continue;
            }
            if (!"ACTIVE".equals(status)) {
                errors.add(
                        err(
                                hs,
                                mon,
                                null,
                                null,
                                "CHUA_DANG_KY_MON",
                                "Không có đăng ký ACTIVE/MG/KH hợp lệ"));
                result.thieu.add("Không có đăng ký môn");
                results.put(mon, result);
                continue;
            }
            if (stage == GiaiDoanTongHop.HK1 || stage == GiaiDoanTongHop.HK2) {
                Long term = stage == GiaiDoanTongHop.HK1 ? hk1 : hk2;
                termCalculator.calculateTerm(hs, mon, term, hk1, hk2, selected, result, errors);
                result.diemCaNam = null;
                result.ketQuaCaNam = null;
            } else {
                CourseResult r1 = new CourseResult(mon, selected.text("ten_mon"), form, status),
                        r2 = new CourseResult(mon, selected.text("ten_mon"), form, status);
                if (c1 != null)
                    termCalculator.calculateTerm(hs, mon, hk1, hk1, hk2, c1, r1, errors);
                else r1.duDuLieu = false;
                if (c2 != null)
                    termCalculator.calculateTerm(hs, mon, hk2, hk1, hk2, c2, r2, errors);
                else r2.duDuLieu = false;
                result.diemHk1 = r1.diemHk1;
                result.diemHk2 = r2.diemHk2;
                result.ketQuaHk1 = r1.ketQuaHk1;
                result.ketQuaHk2 = r2.ketQuaHk2;
                result.diemCaNam = tinhMon.tinhDiemCaNam(r1.diemHk1, r2.diemHk2);
                result.ketQuaCaNam =
                        ("LEVEL".equals(form) && r1.ketQuaHk1 != null && r2.ketQuaHk2 != null)
                                ? r2.ketQuaHk2
                                : null;
                if ("LEVEL".equals(form)) result.duDuLieu = r1.duDuLieu && r2.duDuLieu;
                else result.duDuLieu = result.diemCaNam != null;
                result.thieu.addAll(r1.thieu);
                result.thieu.addAll(r2.thieu);
            }
            result.duDuLieu &= result.thieu.isEmpty();
            results.put(mon, result);
        }
        if (rows.isEmpty())
            errors.add(
                    err(
                            hs,
                            null,
                            null,
                            null,
                            "KHONG_CO_DANG_KY_MON",
                            "Học sinh không có dữ liệu đăng ký môn; cần đối chiếu hồ sơ"));
        if (!rows.isEmpty()
                && results.values().stream().noneMatch(r -> "ACTIVE".equals(r.trangThai)))
            errors.add(
                    err(
                            hs,
                            null,
                            null,
                            null,
                            "KHONG_CO_MON_XEP_LOAI",
                            "Không có môn ACTIVE để xác định mức học tập"));
        for (CourseResult r : results.values())
            for (String m : r.thieu)
                errors.add(err(hs, r.maMon, null, null, "THIEU_DU_LIEU_MON", m));
        Map<Long, String> conduct = new HashMap<>();
        for (Map<String, Object> r : conductRows)
            conduct.put(lng(r.get("ma_hoc_ky")), str(r.get("muc_ren_luyen")));
        String rel1 = conduct.get(hk1), rel2 = conduct.get(hk2);
        boolean thieuRenLuyen =
                stage == GiaiDoanTongHop.HK1
                        ? rel1 == null
                        : stage == GiaiDoanTongHop.HK2
                                ? rel2 == null
                                : rel1 == null || rel2 == null;
        if (thieuRenLuyen) {
            errors.add(
                    err(hs, null, null, null, "THIEU_REN_LUYEN", "Thiếu mức rèn luyện bắt buộc"));
        }
        MucRenLuyen renLuyenNam = xepHocTap.tongHopRenLuyen(rel1, rel2);
        String conductValue =
                stage == GiaiDoanTongHop.HK1
                        ? rel1
                        : stage == GiaiDoanTongHop.HK2
                                ? rel2
                                : renLuyenNam == null ? null : renLuyenNam.name();
        int coPhep = number(attend, "nghi_co_phep"),
                khongPhep = number(attend, "nghi_khong_phep"),
                tong = coPhep + khongPhep;
        if (stage == GiaiDoanTongHop.YEAR
                && (attend == null
                        || number(attend, "so_buoi_ke_hoach") == 0
                        || number(attend, "so_buoi_ke_hoach")
                                != number(attend, "so_buoi_da_diem_danh"))) {
            errors.add(
                    err(
                            hs,
                            null,
                            null,
                            null,
                            "THIEU_DU_LIEU_CHUYEN_CAN",
                            "Dữ liệu điểm danh theo kế hoạch còn thiếu hoặc chưa có kế hoạch"));
        }
        boolean pending = false;
        List<Map<String, Object>> applied = new ArrayList<>();
        if (stage == GiaiDoanTongHop.YEAR) {
            for (Map<String, Object> appeal : appeals) {
                String type = str(appeal.get("loai"));
                String value = str(appeal.get("gia_tri_danh_gia"));
                if ("SPECIAL".equals(type)) {
                    pending = true;
                    continue;
                }
                if ("CONDUCT".equals(type)) {
                    if (Set.of("T", "K", "D", "CD").contains(value)) {
                        conductValue = value;
                        applied.add(appeal);
                    } else {
                        errors.add(
                                err(
                                        hs,
                                        null,
                                        null,
                                        null,
                                        "GIA_TRI_DANH_GIA_LAI_KHONG_HOP_LE",
                                        "Giá trị đánh giá lại rèn luyện không hợp lệ"));
                    }
                    continue;
                }
                if (!"SUBJECT".equals(type)) continue;

                Long subjectId = lng(appeal.get("ma_mon_hoc"));
                CourseResult course = results.get(subjectId);
                boolean eligible = course != null && "ACTIVE".equals(course.trangThai);
                if (!eligible) {
                    errors.add(
                            err(
                                    hs,
                                    subjectId,
                                    null,
                                    null,
                                    "KHONG_DU_DIEU_KIEN_DANH_GIA_LAI",
                                    "Môn không thuộc kết quả cả năm đủ điều kiện đánh giá lại"));
                    continue;
                }
                if ("NUMBER".equals(course.hinhThuc)) {
                    course.diemSau = new BigDecimal(value);
                    course.ketQuaSau = value;
                } else {
                    course.ketQuaSau = value;
                }
                applied.add(appeal);
            }
        }
        boolean academicComplete =
                !rows.isEmpty()
                        && results.values().stream()
                                .anyMatch(course -> "ACTIVE".equals(course.trangThai))
                        && results.values().stream()
                                .allMatch(r -> r.duDuLieu || "KH".equals(r.trangThai));
        if (!academicComplete && errors.isEmpty()) {
            errors.add(
                    err(
                            hs,
                            null,
                            null,
                            null,
                            "THIEU_DU_LIEU_TONG_HOP",
                            "Còn môn học chưa đủ dữ liệu để xếp mức"));
        }
        boolean sourceComplete = errors.isEmpty() && academicComplete;
        List<BigDecimal> numeric = new ArrayList<>();
        List<String> levels = new ArrayList<>();
        for (CourseResult course : results.values()) {
            if (!course.duDuLieu || "KH".equals(course.trangThai)) continue;
            if ("NUMBER".equals(course.hinhThuc)) {
                BigDecimal score = scoreByStage(course, stage);
                if (score != null) numeric.add(score);
            } else {
                String value = levelByStage(course, stage);
                if (value != null) levels.add(value);
            }
        }
        List<CourseResult> numericCourses =
                results.values().stream()
                        .filter(
                                course ->
                                        "NUMBER".equals(course.hinhThuc)
                                                && scoreByStage(course, stage) != null)
                        .toList();
        XepMucHocTapCalculator.XepMuc xepMuc =
                academicComplete
                        ? xepHocTap.xepVaDieuChinhDoMotMon(numeric, levels)
                        : new XepMucHocTapCalculator.XepMuc(null, null, null);
        MucKetQuaHocTap initial = xepMuc.banDau();
        MucKetQuaHocTap adjusted = xepMuc.sauDieuChinh();
        String adjustment =
                xepMuc.viTriMonGayGiam() == null
                        ? null
                        : "Điều chỉnh một mức vì môn "
                                + numericCourses.get(xepMuc.viTriMonGayGiam()).tenMon
                                + " là nguyên nhân duy nhất làm giảm ít nhất hai mức";
        List<Mon> output = results.values().stream().map(CourseResult::toResponse).toList();
        MucRenLuyen relEnum = conductValue == null ? null : MucRenLuyen.valueOf(conductValue);
        QuyetDinhCuoiNam decision =
                stage == GiaiDoanTongHop.YEAR
                        ? xetCuoiNam.xet(
                                ((Number) scope.get("khoi_lop")).intValue(),
                                adjusted,
                                relEnum == null ? null : MucKetQuaHocTap.valueOf(relEnum.name()),
                                tong,
                                sourceComplete,
                                pending)
                        : null;
        HocSinh response =
                new HocSinh(
                        hs,
                        lng(s.get("ma_hoc_sinh")),
                        str(s.get("ma_nghiep_vu")),
                        str(s.get("ho_ten")),
                        output,
                        initial,
                        adjusted,
                        relEnum,
                        coPhep,
                        khongPhep,
                        tong,
                        decision,
                        sourceComplete,
                        adjustment,
                        errors);

        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("phien_ban_cong_thuc", "1.0");
        snapshot.put("ma_ho_so_hoc_sinh_theo_nam", hs);
        snapshot.put("ma_hoc_sinh", s.get("ma_hoc_sinh"));
        snapshot.put("ma_nghiep_vu_hoc_sinh", s.get("ma_nghiep_vu"));
        snapshot.put("ho_ten", s.get("ho_ten"));
        snapshot.put("ma_lop", scope.get("ma_lop"));
        snapshot.put("ma_nam_hoc", scope.get("ma_nam_hoc"));
        snapshot.put("giai_doan_tong_hop", stage);
        snapshot.put("danh_sach_mon_hoc", output);
        snapshot.put("du_lieu_diem_nguon", rows);
        snapshot.put("du_lieu_ren_luyen_nguon", conductRows);
        snapshot.put("du_lieu_chuyen_can_nguon", attend);
        snapshot.put("danh_sach_danh_gia_lai", appeals);
        snapshot.put("muc_hoc_tap_ban_dau", initial);
        snapshot.put("muc_hoc_tap", adjusted);
        snapshot.put("ly_do_dieu_chinh_muc_hoc_tap", adjustment);
        snapshot.put("muc_ren_luyen", relEnum);
        snapshot.put("muc_ren_luyen_hk1", rel1);
        snapshot.put("muc_ren_luyen_hk2", rel2);
        snapshot.put("so_buoi_nghi_co_phep", coPhep);
        snapshot.put("so_buoi_nghi_khong_phep", khongPhep);
        snapshot.put("tong_so_buoi_nghi", tong);
        snapshot.put("quyet_dinh_cuoi_nam", decision);
        snapshot.put("danh_sach_danh_gia_lai_ap_dung", applied);
        snapshot.put("danh_sach_loi", errors);
        snapshot.put("source_preview_token", token);
        snapshot.put("thoi_diem_tong_hop_utc", Instant.now().toString());
        return new InternalStudent(hs, response, snapshot);
    }

    private static BigDecimal scoreByStage(CourseResult course, GiaiDoanTongHop stage) {
        if (stage == GiaiDoanTongHop.HK1) return course.diemHk1;
        if (stage == GiaiDoanTongHop.HK2) return course.diemHk2;
        return course.diemSau != null ? course.diemSau : course.diemCaNam;
    }

    private static String levelByStage(CourseResult course, GiaiDoanTongHop stage) {
        if (stage == GiaiDoanTongHop.HK1) return course.ketQuaHk1;
        if (stage == GiaiDoanTongHop.HK2) return course.ketQuaHk2;
        return course.ketQuaSau != null ? course.ketQuaSau : course.ketQuaCaNam;
    }

    private static Loi err(Long hs, Long mon, Long column, Long term, String code, String message) {
        return new Loi(hs, mon, column, term, code, message);
    }

    static final class CourseTerm {
        final Map<Long, Map<String, Object>> columns = new TreeMap<>();
        final Map<String, Object> first;

        CourseTerm(Map<String, Object> row) {
            first = row;
        }

        String text(String key) {
            return str(first.get(key));
        }
    }

    static final class CourseResult {
        final Long maMon;
        final String tenMon;
        final String hinhThuc;
        final String trangThai;
        final List<String> thieu = new ArrayList<>();
        BigDecimal diemHk1, diemHk2, diemCaNam, diemSau;
        String ketQuaHk1, ketQuaHk2, ketQuaCaNam, ketQuaSau;
        boolean duDuLieu = true;

        CourseResult(Long mon, String ten, String form, String status) {
            maMon = mon;
            tenMon = ten;
            hinhThuc = form;
            trangThai = status;
        }

        void setTerm(long term, long hk1, long hk2, BigDecimal value) {
            if (term == hk1) diemHk1 = value;
            else if (term == hk2) diemHk2 = value;
        }

        void setLevel(long term, long hk1, long hk2, String value) {
            if (term == hk1) ketQuaHk1 = value;
            else if (term == hk2) ketQuaHk2 = value;
        }

        Mon toResponse() {
            return new Mon(
                    maMon,
                    tenMon,
                    hinhThuc,
                    trangThai,
                    diemHk1,
                    diemHk2,
                    diemCaNam,
                    ketQuaHk1,
                    ketQuaHk2,
                    ketQuaCaNam,
                    diemSau,
                    ketQuaSau,
                    duDuLieu,
                    List.copyOf(thieu));
        }
    }

    private static String str(Object value) {
        return value == null ? null : value.toString();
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
}
