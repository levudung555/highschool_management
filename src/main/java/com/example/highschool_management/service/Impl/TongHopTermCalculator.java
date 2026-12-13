package com.example.highschool_management.service.impl;

import static com.example.highschool_management.dto.response.TongHopResponses.Loi;

import com.example.highschool_management.enums.*;
import com.example.highschool_management.service.impl.TongHopStudentCalculator.CourseResult;
import com.example.highschool_management.service.impl.TongHopStudentCalculator.CourseTerm;
import com.example.highschool_management.service.TinhKetQuaMonHocCalculator;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Component;

@Component
public class TongHopTermCalculator {
    private final TinhKetQuaMonHocCalculator tinhMon;

    public TongHopTermCalculator(TinhKetQuaMonHocCalculator tinhMon) {
        this.tinhMon = tinhMon;
    }

    void calculateTerm(
            long hs,
            long mon,
            long term,
            long hk1,
            long hk2,
            CourseTerm c,
            CourseResult out,
            List<Loi> errors) {
        Map<Long, Map<String, Object>> cols = c.columns;
        if (cols.isEmpty()) {
            out.thieu.add("Mẫu cột điểm chưa được cấu hình");
            errors.add(
                    err(
                            hs,
                            mon,
                            null,
                            term,
                            "MAU_COT_DIEM_KHONG_HOP_LE",
                            "Không tìm thấy cột điểm áp dụng cho môn"));
            out.duDuLieu = false;
            return;
        }
        List<Map<String, Object>> tx =
                cols.values().stream().filter(r -> "TX".equals(r.get("loai"))).toList();
        List<Map<String, Object>> gk =
                cols.values().stream().filter(r -> "GK".equals(r.get("loai"))).toList();
        List<Map<String, Object>> ck =
                cols.values().stream().filter(r -> "CK".equals(r.get("loai"))).toList();
        if ("NUMBER".equals(out.hinhThuc)) {
            boolean missing = false;
            for (Map<String, Object> column : tx) {
                if (column.get("diem_so_nhan_10") == null) {
                    out.thieu.add("Thiếu điểm TX: " + column.get("ma_nghiep_vu"));
                    errors.add(
                            err(
                                    hs,
                                    mon,
                                    lng(column.get("ma_cot_diem")),
                                    term,
                                    "THIEU_DIEM_TX",
                                    "Môn " + out.tenMon + " chưa có điểm thường xuyên"));
                    missing = true;
                }
            }
            missing |= !kiemTraCotDinhKy(hs, mon, term, gk, "GK", out, errors);
            missing |= !kiemTraCotDinhKy(hs, mon, term, ck, "CK", out, errors);
            if (tx.isEmpty()) {
                out.thieu.add("Mẫu không có cột TX");
                errors.add(
                        err(
                                hs,
                                mon,
                                null,
                                term,
                                "MAU_COT_DIEM_KHONG_HOP_LE",
                                "Mẫu môn điểm số phải có cột TX"));
                missing = true;
            }
            if (!missing) {
                List<Integer> scores = new ArrayList<>();
                for (Map<String, Object> column : tx) {
                    scores.add(integer(column.get("diem_so_nhan_10")));
                }
                scores.add(integer(gk.getFirst().get("diem_so_nhan_10")));
                scores.add(integer(ck.getFirst().get("diem_so_nhan_10")));
                BigDecimal average = tinhMon.tinhDiemHocKy(scores, tx.size());
                out.setTerm(term, hk1, hk2, average);
            } else {
                out.duDuLieu = false;
            }
        } else {
            if (tx.isEmpty() && gk.isEmpty() && ck.isEmpty()) {
                out.thieu.add("Mẫu đánh giá bằng mức không có cột");
                out.duDuLieu = false;
                return;
            }
            List<String> marks = new ArrayList<>();
            for (Map<String, Object> column : cols.values()) {
                String result = str(column.get("ket_qua_dat_hoac_chua_dat"));
                if (result == null) {
                    out.thieu.add("Thiếu lần đánh giá: " + column.get("ma_nghiep_vu"));
                    errors.add(
                            err(
                                    hs,
                                    mon,
                                    lng(column.get("ma_cot_diem")),
                                    term,
                                    "THIEU_LAN_DANH_GIA",
                                    "Môn " + out.tenMon + " còn thiếu lần đánh giá"));
                }
                marks.add(result);
            }
            String level = tinhMon.tinhMonMuc(marks);
            if (level == null) out.duDuLieu = false;
            else out.setLevel(term, hk1, hk2, level);
        }
    }

    private boolean kiemTraCotDinhKy(
            long hs,
            long mon,
            long term,
            List<Map<String, Object>> columns,
            String label,
            CourseResult result,
            List<Loi> errors) {
        if (columns.size() != 1) {
            result.thieu.add("Mẫu cột " + label + " không hợp lệ");
            Long columnId = columns.isEmpty() ? null : lng(columns.getFirst().get("ma_cot_diem"));
            errors.add(
                    err(
                            hs,
                            mon,
                            columnId,
                            term,
                            "MAU_COT_DIEM_KHONG_HOP_LE",
                            "Cần đúng một cột " + label));
            return false;
        }
        Map<String, Object> column = columns.getFirst();
        if (column.get("diem_so_nhan_10") != null) return true;
        result.thieu.add("Thiếu điểm " + label);
        String code = "GK".equals(label) ? "THIEU_DIEM_GK" : "THIEU_DIEM_CK";
        errors.add(
                err(
                        hs,
                        mon,
                        lng(column.get("ma_cot_diem")),
                        term,
                        code,
                        "Môn " + result.tenMon + " chưa có điểm " + label));
        return false;
    }

    private static Loi err(Long hs, Long mon, Long column, Long term, String code, String message) {
        return new Loi(hs, mon, column, term, code, message);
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
}
