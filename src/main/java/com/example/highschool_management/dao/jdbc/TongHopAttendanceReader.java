package com.example.highschool_management.dao.jdbc;

import java.time.LocalDate;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class TongHopAttendanceReader {
    private final JdbcTemplate jdbc;

    public TongHopAttendanceReader(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> layChuyenCan(
            List<Long> hs, long nam, LocalDate batDau, LocalDate chot) {
        if (hs.isEmpty()) return List.of();
        List<Long> hoSoIds = layHoSoIdsTrongNamHoc(hs, nam);
        if (hoSoIds.isEmpty()) return List.of();

        String sql =
                """
                SELECT h.ma_dinh_danh AS ma_ho_so,
                       b.ngay_diem_danh,
                       b.phien_ban AS version_buoi,
                       k.ma_dinh_danh AS ma_ket_qua_diem_danh,
                       k.phien_ban AS version_ket_qua,
                       k.trang_thai,
                       x.phien_ban AS version_lich_su
                FROM ho_so_hoc_sinh_theo_nam h
                JOIN lich_su_xep_lop x
                  ON x.ma_ho_so_hoc_sinh_theo_nam = h.ma_dinh_danh
                JOIN buoi_diem_danh b
                  ON b.ma_lop = x.ma_lop
                 AND b.tinh_vao_chuyen_can_ca_nam = 1
                LEFT JOIN ket_qua_diem_danh k
                  ON k.ma_buoi_diem_danh = b.ma_dinh_danh
                 AND k.ma_ho_so_hoc_sinh_theo_nam = h.ma_dinh_danh
                WHERE h.ma_nam_hoc = ?
                  AND h.ma_dinh_danh IN (%s)
                  AND b.ngay_diem_danh BETWEEN ? AND ?
                  AND x.ngay_bat_dau <= b.ngay_diem_danh
                  AND (x.ngay_ket_thuc IS NULL OR b.ngay_diem_danh < x.ngay_ket_thuc)
                ORDER BY h.ma_dinh_danh, b.ngay_diem_danh
                """
                        .formatted(marks(hoSoIds.size()));

        List<Object> arguments = new ArrayList<>();
        arguments.add(nam);
        arguments.addAll(hoSoIds);
        arguments.add(batDau);
        arguments.add(chot);

        List<AttendanceRow> rows =
                jdbc.query(sql, (rs, n) -> readAttendanceRow(rs), arguments.toArray());
        return tongHopChuyenCan(hoSoIds, rows);
    }

    private List<Long> layHoSoIdsTrongNamHoc(List<Long> hoSoIds, long namHocId) {
        String sql =
                """
                SELECT ma_dinh_danh
                FROM ho_so_hoc_sinh_theo_nam
                WHERE ma_nam_hoc = ?
                  AND ma_dinh_danh IN (%s)
                """
                        .formatted(marks(hoSoIds.size()));

        List<Object> arguments = new ArrayList<>();
        arguments.add(namHocId);
        arguments.addAll(hoSoIds);
        return jdbc.query(sql, (rs, rowNum) -> rs.getLong("ma_dinh_danh"), arguments.toArray());
    }

    private AttendanceRow readAttendanceRow(java.sql.ResultSet result)
            throws java.sql.SQLException {
        return new AttendanceRow(
                result.getLong("ma_ho_so"),
                result.getDate("ngay_diem_danh").toLocalDate(),
                result.getInt("version_buoi"),
                nullableLong(result, "ma_ket_qua_diem_danh"),
                nullableInteger(result, "version_ket_qua"),
                result.getString("trang_thai"),
                result.getInt("version_lich_su"));
    }

    private List<Map<String, Object>> tongHopChuyenCan(
            List<Long> hoSoIds, List<AttendanceRow> rows) {
        Map<AttendanceDayKey, AttendanceDayTotals> totalsByDay = new LinkedHashMap<>();
        for (AttendanceRow row : rows) {
            AttendanceDayKey key = new AttendanceDayKey(row.hoSoId(), row.ngay());
            AttendanceDayTotals totals =
                    totalsByDay.computeIfAbsent(key, ignored -> new AttendanceDayTotals());
            totals.add(row);
        }

        Map<Long, AttendanceTotals> totalsByStudent = new LinkedHashMap<>();
        for (Long hoSoId : hoSoIds) {
            totalsByStudent.put(hoSoId, new AttendanceTotals());
        }
        for (Map.Entry<AttendanceDayKey, AttendanceDayTotals> entry : totalsByDay.entrySet()) {
            AttendanceTotals totals = totalsByStudent.get(entry.getKey().hoSoId());
            if (totals != null) {
                totals.add(entry.getValue());
            }
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<Long, AttendanceTotals> entry : totalsByStudent.entrySet()) {
            result.add(entry.getValue().toMap(entry.getKey()));
        }
        return result;
    }

    private static Long nullableLong(java.sql.ResultSet result, String column)
            throws java.sql.SQLException {
        long value = result.getLong(column);
        return result.wasNull() ? null : value;
    }

    private static Integer nullableInteger(java.sql.ResultSet result, String column)
            throws java.sql.SQLException {
        int value = result.getInt(column);
        return result.wasNull() ? null : value;
    }

    private record AttendanceRow(
            long hoSoId,
            LocalDate ngay,
            int versionBuoi,
            Long ketQuaId,
            Integer versionKetQua,
            String trangThai,
            int versionLichSu) {}

    private record AttendanceDayKey(long hoSoId, LocalDate ngay) {}

    private static class AttendanceDayTotals {
        private int soBuoiKeHoach;
        private int soBuoiDaDiemDanh;
        private int versionBuoi;
        private int versionKetQua;
        private int versionLichSu;
        private boolean nghiKhongPhep;
        private boolean nghiCoPhep;

        private void add(AttendanceRow row) {
            soBuoiKeHoach++;
            versionBuoi += row.versionBuoi();
            versionLichSu = Math.max(versionLichSu, row.versionLichSu());

            if (row.ketQuaId() != null) {
                soBuoiDaDiemDanh++;
                versionKetQua += row.versionKetQua() == null ? 0 : row.versionKetQua();
            }
            nghiKhongPhep |= "K".equals(row.trangThai());
            nghiCoPhep |= "P".equals(row.trangThai());
        }
    }

    private static class AttendanceTotals {
        private int soBuoiKeHoach;
        private int soBuoiDaDiemDanh;
        private int nghiKhongPhep;
        private int nghiCoPhep;
        private int versionBuoi;
        private int versionKetQua;
        private int versionLichSu;

        private void add(AttendanceDayTotals day) {
            soBuoiKeHoach += day.soBuoiKeHoach;
            soBuoiDaDiemDanh += day.soBuoiDaDiemDanh;
            versionBuoi += day.versionBuoi;
            versionKetQua += day.versionKetQua;
            versionLichSu += day.versionLichSu;
            if (day.nghiKhongPhep) {
                nghiKhongPhep++;
            } else if (day.nghiCoPhep) {
                nghiCoPhep++;
            }
        }

        private Map<String, Object> toMap(long hoSoId) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("ma_ho_so", hoSoId);
            row.put("so_buoi_ke_hoach", soBuoiKeHoach);
            row.put("so_buoi_da_diem_danh", soBuoiDaDiemDanh);
            row.put("nghi_khong_phep", nghiKhongPhep);
            row.put("nghi_co_phep", nghiCoPhep);
            row.put("version_buoi_diem_danh", versionBuoi);
            row.put("version_ket_qua_diem_danh", versionKetQua);
            row.put("version_lich_su_xep_lop", versionLichSu);
            return row;
        }
    }

    private static String marks(int count) {
        return String.join(",", Collections.nCopies(count, "?"));
    }
}
