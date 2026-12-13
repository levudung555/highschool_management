package com.example.highschool_management.dao.jdbc;

import java.time.LocalDate;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class TongHopCourseReader {
    private final JdbcTemplate jdbc;

    public TongHopCourseReader(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> layMonVaDiem(
            List<Long> hs, long hk1, long hk2, LocalDate ngay) {
        if (hs.isEmpty()) return List.of();
        List<Map<String, Object>> enrollments = layDangKyMon(hs, hk1, hk2);
        List<Map<String, Object>> columns = layCotDiemTheoHocSinh(hs, hk1, hk2);
        Map<CourseKey, List<Map<String, Object>>> columnsByCourse = groupColumns(columns);
        Map<ScoreKey, Map<String, Object>> scoresByStudentAndColumn =
                layDiemTheoHocSinhVaCot(hs, columns);

        return ghepDangKyCotDiemVaDiem(enrollments, columnsByCourse, scoresByStudentAndColumn);
    }

    private List<Map<String, Object>> layDangKyMon(List<Long> hoSoIds, long hocKy1, long hocKy2) {
        String sql =
                """
                SELECT dk.ma_ho_so_hoc_sinh_theo_nam AS ma_ho_so,
                       dk.ma_hoc_ky,
                       dk.ma_mon_hoc,
                       dk.phien_ban AS version_dang_ky,
                       dk.trang_thai,
                       dk.can_cu,
                       m.phien_ban AS version_mon_hoc,
                       m.ten AS ten_mon,
                       m.hinh_thuc_danh_gia
                FROM dang_ky_hoc_mon dk
                JOIN mon_hoc m ON m.ma_dinh_danh = dk.ma_mon_hoc
                WHERE dk.ma_ho_so_hoc_sinh_theo_nam IN (%s)
                  AND dk.ma_hoc_ky IN (?, ?)
                ORDER BY dk.ma_ho_so_hoc_sinh_theo_nam, dk.ma_hoc_ky, dk.ma_mon_hoc
                """
                        .formatted(marks(hoSoIds.size()));
        return jdbc.query(sql, (rs, rowNum) -> map(rs), args(hoSoIds, hocKy1, hocKy2));
    }

    private List<Map<String, Object>> layCotDiemTheoHocSinh(
            List<Long> hoSoIds, long hocKy1, long hocKy2) {
        String sql =
                """
                SELECT DISTINCT x.ma_ho_so_hoc_sinh_theo_nam AS ma_ho_so,
                       hk.ma_dinh_danh AS ma_hoc_ky,
                       ml.ma_mon_hoc,
                       cd.ma_dinh_danh AS ma_cot_diem,
                       cd.ma_nghiep_vu,
                       cd.loai,
                       cd.phien_ban AS version_cot_diem,
                       cdal.phien_ban AS version_ap_dung,
                       ml.phien_ban AS version_mon_lop
                FROM lich_su_xep_lop x
                JOIN ho_so_hoc_sinh_theo_nam h
                  ON h.ma_dinh_danh = x.ma_ho_so_hoc_sinh_theo_nam
                JOIN hoc_ky hk ON hk.ma_nam_hoc = h.ma_nam_hoc
                JOIN mon_lop_hoc_ky ml
                  ON ml.ma_lop = x.ma_lop
                 AND ml.ma_hoc_ky = hk.ma_dinh_danh
                JOIN cot_diem_ap_dung_cho_lop cdal
                  ON cdal.ma_mon_lop_hoc_ky = ml.ma_dinh_danh
                JOIN cot_diem cd
                  ON cd.ma_dinh_danh = cdal.ma_cot_diem
                 AND cd.ma_hoc_ky = hk.ma_dinh_danh
                 AND cd.ma_mon_hoc = ml.ma_mon_hoc
                WHERE x.ma_ho_so_hoc_sinh_theo_nam IN (%s)
                  AND hk.ma_dinh_danh IN (?, ?)
                  AND x.ngay_bat_dau <= hk.ngay_ket_thuc
                  AND (x.ngay_ket_thuc IS NULL OR hk.ngay_bat_dau < x.ngay_ket_thuc)
                ORDER BY x.ma_ho_so_hoc_sinh_theo_nam, hk.ma_dinh_danh,
                         ml.ma_mon_hoc, cd.ma_dinh_danh
                """
                        .formatted(marks(hoSoIds.size()));
        return jdbc.query(sql, (rs, rowNum) -> map(rs), args(hoSoIds, hocKy1, hocKy2));
    }

    private Map<CourseKey, List<Map<String, Object>>> groupColumns(
            List<Map<String, Object>> columns) {
        Map<CourseKey, List<Map<String, Object>>> grouped = new LinkedHashMap<>();
        for (Map<String, Object> column : columns) {
            CourseKey key = courseKey(column);
            grouped.computeIfAbsent(key, ignored -> new ArrayList<>()).add(column);
        }
        return grouped;
    }

    private Map<ScoreKey, Map<String, Object>> layDiemTheoHocSinhVaCot(
            List<Long> hoSoIds, List<Map<String, Object>> columns) {
        List<Long> columnIds =
                columns.stream().map(column -> number(column, "ma_cot_diem")).distinct().toList();
        if (columnIds.isEmpty()) return Map.of();

        String sql =
                """
                SELECT ma_ho_so_hoc_sinh_theo_nam AS ma_ho_so,
                       ma_cot_diem,
                       phien_ban AS version_diem,
                       diem_so_nhan_10,
                       ket_qua_dat_hoac_chua_dat
                FROM diem_hoc_sinh
                WHERE ma_ho_so_hoc_sinh_theo_nam IN (%s)
                  AND ma_cot_diem IN (%s)
                """
                        .formatted(marks(hoSoIds.size()), marks(columnIds.size()));

        List<Object> arguments = new ArrayList<>(hoSoIds);
        arguments.addAll(columnIds);
        List<Map<String, Object>> scores =
                jdbc.query(sql, (rs, rowNum) -> map(rs), arguments.toArray());

        Map<ScoreKey, Map<String, Object>> scoresByKey = new HashMap<>();
        for (Map<String, Object> score : scores) {
            ScoreKey key = new ScoreKey(number(score, "ma_ho_so"), number(score, "ma_cot_diem"));
            scoresByKey.put(key, score);
        }
        return scoresByKey;
    }

    private List<Map<String, Object>> ghepDangKyCotDiemVaDiem(
            List<Map<String, Object>> enrollments,
            Map<CourseKey, List<Map<String, Object>>> columnsByCourse,
            Map<ScoreKey, Map<String, Object>> scoresByKey) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> enrollment : enrollments) {
            CourseKey courseKey = courseKey(enrollment);
            List<Map<String, Object>> columns = columnsByCourse.get(courseKey);
            if (columns == null || columns.isEmpty()) {
                result.add(taoDongTongHop(enrollment, null, null));
                continue;
            }

            for (Map<String, Object> column : columns) {
                ScoreKey scoreKey = new ScoreKey(courseKey.hoSoId(), number(column, "ma_cot_diem"));
                result.add(taoDongTongHop(enrollment, column, scoresByKey.get(scoreKey)));
            }
        }
        return result;
    }

    private Map<String, Object> taoDongTongHop(
            Map<String, Object> enrollment, Map<String, Object> column, Map<String, Object> score) {
        Map<String, Object> row = new LinkedHashMap<>(enrollment);
        row.put("ma_cot_diem", value(column, "ma_cot_diem"));
        row.put("ma_nghiep_vu", value(column, "ma_nghiep_vu"));
        row.put("loai", value(column, "loai"));
        row.put("version_cot_diem", value(column, "version_cot_diem"));
        row.put("version_ap_dung", value(column, "version_ap_dung"));
        row.put("version_mon_lop", value(column, "version_mon_lop"));
        row.put("version_diem", value(score, "version_diem"));
        row.put("diem_so_nhan_10", value(score, "diem_so_nhan_10"));
        row.put("ket_qua_dat_hoac_chua_dat", value(score, "ket_qua_dat_hoac_chua_dat"));
        return row;
    }

    private CourseKey courseKey(Map<String, Object> row) {
        return new CourseKey(
                number(row, "ma_ho_so"), number(row, "ma_hoc_ky"), number(row, "ma_mon_hoc"));
    }

    private long number(Map<String, Object> row, String field) {
        return ((Number) row.get(field)).longValue();
    }

    private Object value(Map<String, Object> row, String field) {
        return row == null ? null : row.get(field);
    }

    private record CourseKey(long hoSoId, long hocKyId, long monHocId) {}

    private record ScoreKey(long hoSoId, long cotDiemId) {}

    private static Map<String, Object> map(java.sql.ResultSet result) throws java.sql.SQLException {
        Map<String, Object> row = new LinkedHashMap<>();
        var metadata = result.getMetaData();
        for (int i = 1; i <= metadata.getColumnCount(); i++) {
            row.put(metadata.getColumnLabel(i), result.getObject(i));
        }
        return row;
    }

    private static String marks(int count) {
        return String.join(",", Collections.nCopies(count, "?"));
    }

    private static Object[] args(List<Long> ids, long hk1, long hk2) {
        List<Object> arguments = new ArrayList<>(ids);
        arguments.add(hk1);
        arguments.add(hk2);
        return arguments.toArray();
    }
}
