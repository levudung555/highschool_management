package com.example.highschool_management.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import com.example.highschool_management.exception.LoiNamHoc;

@Service
@RequiredArgsConstructor
public class NamHocWriteGuard {
    private final JdbcTemplate jdbc;
    private final Clock clock;

    public void kiemTraNamHoc(long namHocId) {
        List<LocalDate> ngayKetThuc =
                jdbc.query(
                        "SELECT ngay_ket_thuc FROM nam_hoc WHERE ma_dinh_danh = ?",
                        (rs, row) -> rs.getDate("ngay_ket_thuc").toLocalDate(),
                        namHocId);

        if (ngayKetThuc.isEmpty()) {
            throw new LoiNamHoc(404, "YEAR_NOT_FOUND", "yearId", "Không tìm thấy năm học");
        }

        if (LocalDate.now(clock).isAfter(ngayKetThuc.getFirst())) {
            throw new LoiNamHoc(
                    409,
                    "SCHOOL_YEAR_CLOSED",
                    "yearId",
                    "Năm học đã kết thúc. Dữ liệu chỉ được xem, không thể thực hiện thao tác mới.");
        }
    }

    public void kiemTraHocKy(long hocKyId) {
        List<Long> namHocIds =
                jdbc.query(
                        "SELECT ma_nam_hoc FROM hoc_ky WHERE ma_dinh_danh = ?",
                        (rs, row) -> rs.getLong("ma_nam_hoc"),
                        hocKyId);

        if (namHocIds.isEmpty()) {
            throw new LoiNamHoc(404, "TERM_NOT_FOUND", "termId", "Không tìm thấy học kỳ");
        }

        kiemTraNamHoc(namHocIds.getFirst());
    }

    public void kiemTraLop(long lopId) {
        List<Long> namHocIds =
                jdbc.query(
                        "SELECT ma_nam_hoc FROM lop_hoc WHERE ma_dinh_danh = ?",
                        (rs, row) -> rs.getLong("ma_nam_hoc"),
                        lopId);

        if (namHocIds.isEmpty()) {
            throw new LoiNamHoc(404, "CLASS_NOT_FOUND", "classId", "Không tìm thấy lớp");
        }

        kiemTraNamHoc(namHocIds.getFirst());
    }

    public void kiemTraHoSoNam(long hoSoNamId) {
        List<Long> namHocIds =
                jdbc.query(
                        "SELECT ma_nam_hoc FROM ho_so_hoc_sinh_theo_nam WHERE ma_dinh_danh = ?",
                        (rs, row) -> rs.getLong("ma_nam_hoc"),
                        hoSoNamId);

        if (namHocIds.isEmpty()) {
            throw new LoiNamHoc(
                    404, "STUDENT_YEAR_NOT_FOUND", "studentYearId", "Không tìm thấy hồ sơ năm học");
        }

        kiemTraNamHoc(namHocIds.getFirst());
    }

    public void kiemTraHocSinhTrongNam(long hocSinhId, long namHocId) {
        Integer count =
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM ho_so_hoc_sinh_theo_nam "
                                + "WHERE ma_hoc_sinh = ? AND ma_nam_hoc = ?",
                        Integer.class,
                        hocSinhId,
                        namHocId);

        if (count == null || count == 0) {
            throw new LoiNamHoc(
                    404,
                    "STUDENT_YEAR_NOT_FOUND",
                    "yearId",
                    "Học sinh không có hồ sơ trong năm học đã chọn");
        }

        kiemTraNamHoc(namHocId);
    }
}
