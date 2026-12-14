package com.example.highschool_management.dao.jdbc;

import com.example.highschool_management.dao.DiemDanhDao;
import com.example.highschool_management.dto.response.PhieuDiemDanhResponse.Dong;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class DiemDanhDaoImpl implements DiemDanhDao {
    private final JdbcTemplate jdbc;

    @Override
    public Optional<KhoangNamHoc> khoangNamHoc(long namHocId) {
        return jdbc.query(
                        "SELECT ngay_bat_dau, ngay_ket_thuc FROM nam_hoc WHERE ma_dinh_danh = ? FOR UPDATE",
                        (rs, row) ->
                                new KhoangNamHoc(
                                        rs.getObject("ngay_bat_dau", LocalDate.class),
                                        rs.getObject("ngay_ket_thuc", LocalDate.class)),
                        namHocId)
                .stream()
                .findFirst();
    }

    @Override
    public List<Long> lopTheoNamHoc(long namHocId) {
        return jdbc.queryForList(
                "SELECT ma_dinh_danh FROM lop_hoc WHERE ma_nam_hoc=? ORDER BY ten",
                Long.class,
                namHocId);
    }

    @Override
    public List<BuoiKeHoach> layKeHoach(long namHocId) {
        return jdbc.query("""
                SELECT b.ma_lop, b.ngay_diem_danh, b.buoi_hoc, b.tinh_vao_chuyen_can_ca_nam
                FROM buoi_diem_danh b
                JOIN lop_hoc l ON l.ma_dinh_danh = b.ma_lop
                WHERE l.ma_nam_hoc = ?
                """, (rs, row) -> new BuoiKeHoach(rs.getLong("ma_lop"),
                rs.getObject("ngay_diem_danh", LocalDate.class), rs.getString("buoi_hoc"),
                rs.getBoolean("tinh_vao_chuyen_can_ca_nam")), namHocId);
    }

    @Override
    public void taoCacBuoi(List<BuoiKeHoach> cacBuoi) {
        if (cacBuoi.isEmpty()) return;

        jdbc.batchUpdate("""
                INSERT INTO buoi_diem_danh
                    (ma_lop, ngay_diem_danh, buoi_hoc, tinh_vao_chuyen_can_ca_nam)
                VALUES (?, ?, ?, ?)
                """, cacBuoi, 500, (statement, buoi) -> {
            statement.setLong(1, buoi.lopId());
            statement.setObject(2, buoi.ngay());
            statement.setString(3, buoi.buoiHoc());
            statement.setBoolean(4, buoi.tinhChuyenCan());
        });
    }

    @Override
    public Optional<HocKy> timHocKy(long lop, LocalDate ngay, boolean khoa) {
        // Khóa lớp khi lưu để UC05 không chuyển học sinh giữa lúc kiểm tra và ghi.
        String sql = """
                SELECT k.ma_dinh_danh, k.so_thu_tu_hoc_ky
                FROM lop_hoc l JOIN hoc_ky k ON k.ma_nam_hoc = l.ma_nam_hoc
                WHERE l.ma_dinh_danh = ? AND ? BETWEEN k.ngay_bat_dau AND k.ngay_ket_thuc
                """;
        return jdbc.query(sql + (khoa ? " FOR UPDATE" : ""),
                (rs, i) -> new HocKy(rs.getLong(1), rs.getInt(2)), lop, ngay).stream().findFirst();
    }

    @Override
    public Optional<Long> timGiaoVienChuNhiem(String user, long lop, long ky, boolean khoa) {
        String sql = """
                SELECT t.ma_dinh_danh
                FROM tai_khoan t JOIN phan_cong_chu_nhiem p ON p.ma_can_bo = t.ma_can_bo
                WHERE t.ten_dang_nhap = ? AND t.vai_tro = 'TEACHER' AND t.dang_hoat_dong = 1
                  AND p.ma_lop = ? AND p.ma_hoc_ky = ?
                """;
        return jdbc.queryForList(sql + (khoa ? " FOR UPDATE" : ""), Long.class, user, lop, ky)
                .stream().findFirst();
    }

    @Override
    public Optional<Buoi> timBuoi(long lop, LocalDate ngay, String buoi, boolean khoa) {
        String sql = """
                SELECT ma_dinh_danh, tinh_vao_chuyen_can_ca_nam, ngay_mo_khoa, phien_ban
                FROM buoi_diem_danh
                WHERE ma_lop = ? AND ngay_diem_danh = ? AND buoi_hoc = ?
                """;
        return jdbc.query(sql + (khoa ? " FOR UPDATE" : ""),
                (rs, i) -> new Buoi(rs.getLong(1), rs.getBoolean(2), rs.getObject(3, LocalDate.class),
                        rs.getInt(4)), lop, ngay, buoi).stream().findFirst();
    }

    @Override
    public int capNhatKhoa(long maBuoi, LocalDate ngayMoKhoa, int phienBan) {
        return jdbc.update("""
                UPDATE buoi_diem_danh SET ngay_mo_khoa = ?, phien_ban = phien_ban + 1
                WHERE ma_dinh_danh = ? AND phien_ban = ?
                """, ngayMoKhoa, maBuoi, phienBan);
    }

    @Override
    public List<Dong> docPhieu(long lop, LocalDate ngay, long maBuoi) {
        // Ngày kết thúc thuộc lớp mới. LEFT JOIN giữ cả học sinh chưa có kết quả.
        return jdbc.query("""
                SELECT h.ma_dinh_danh, s.ma_nghiep_vu, s.ho_ten, d.trang_thai, COALESCE(d.phien_ban, 0)
                FROM lich_su_xep_lop x
                JOIN ho_so_hoc_sinh_theo_nam h ON h.ma_dinh_danh = x.ma_ho_so_hoc_sinh_theo_nam
                JOIN hoc_sinh s ON s.ma_dinh_danh = h.ma_hoc_sinh
                LEFT JOIN ket_qua_diem_danh d ON d.ma_ho_so_hoc_sinh_theo_nam = h.ma_dinh_danh
                                             AND d.ma_buoi_diem_danh = ?
                WHERE x.ma_lop = ? AND x.ngay_bat_dau <= ?
                  AND (x.ngay_ket_thuc IS NULL OR x.ngay_ket_thuc > ?)
                ORDER BY s.ho_ten, s.ma_dinh_danh
                """, (rs, i) -> new Dong(rs.getLong(1), rs.getString(2), rs.getString(3),
                rs.getString(4), rs.getInt(5)), maBuoi, lop, ngay, ngay);
    }

    @Override
    public void them(long maBuoi, long hoSo, String trangThai) {
        jdbc.update("""
                INSERT INTO ket_qua_diem_danh(ma_buoi_diem_danh, ma_ho_so_hoc_sinh_theo_nam, trang_thai)
                VALUES (?, ?, ?)
                """, maBuoi, hoSo, trangThai);
    }

    @Override
    public int sua(long maBuoi, long hoSo, String trangThai, int phienBan) {
        return jdbc.update("""
                UPDATE ket_qua_diem_danh SET trang_thai = ?, phien_ban = phien_ban + 1
                WHERE ma_buoi_diem_danh = ? AND ma_ho_so_hoc_sinh_theo_nam = ? AND phien_ban = ?
                """, trangThai, maBuoi, hoSo, phienBan);
    }
}
