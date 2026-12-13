package com.example.highschool_management.dao.jdbc;

import com.example.highschool_management.dao.SoDiemDao;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import javax.sql.DataSource;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

@Repository
public class SoDiemDaoImpl implements SoDiemDao {
    private static final String DIEM_SELECT =
            """
            SELECT ma_dinh_danh,
                   ma_ho_so_hoc_sinh_theo_nam,
                   ma_cot_diem,
                   ma_mon_lop_hoc_ky,
                   ma_dot_nhap_diem,
                   diem_so_nhan_10,
                   ket_qua_dat_hoac_chua_dat,
                   ghi_chu,
                   phien_ban
            FROM diem_hoc_sinh
            """;

    private final DataSource dataSource;

    public SoDiemDaoImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Optional<PhamVi> layPhamVi(long id) {
        String sql =
                """
                SELECT ml.ma_dinh_danh AS ma_mon_lop_hoc_ky, ml.ma_lop, l.ten AS ten_lop,
                       ml.ma_hoc_ky, h.so_thu_tu_hoc_ky, n.ma_dinh_danh AS ma_nam_hoc,
                       h.ngay_bat_dau AS ngay_bat_dau_hoc_ky, h.ngay_ket_thuc AS ngay_ket_thuc_hoc_ky,
                       n.ma_nghiep_vu AS nam_hoc, ml.ma_mon_hoc, m.ten AS ten_mon_hoc,
                       m.hinh_thuc_danh_gia
                FROM mon_lop_hoc_ky ml
                JOIN lop_hoc l ON l.ma_dinh_danh=ml.ma_lop
                JOIN hoc_ky h ON h.ma_dinh_danh=ml.ma_hoc_ky
                JOIN nam_hoc n ON n.ma_dinh_danh=h.ma_nam_hoc
                JOIN mon_hoc m ON m.ma_dinh_danh=ml.ma_mon_hoc
                WHERE ml.ma_dinh_danh=? AND l.ma_nam_hoc=h.ma_nam_hoc
                """;
        try (JdbcTransactionConnection c = connection();
                PreparedStatement ps = c.get().prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(readPhamVi(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public List<PhamVi> layPhanCong(long hocKy, Long lop, Long mon, Long canBo, boolean office) {
        StringBuilder sql =
                new StringBuilder(
                        """
                SELECT ml.ma_dinh_danh AS ma_mon_lop_hoc_ky, ml.ma_lop, l.ten AS ten_lop,
                       ml.ma_hoc_ky, h.so_thu_tu_hoc_ky, n.ma_dinh_danh AS ma_nam_hoc,
                       h.ngay_bat_dau AS ngay_bat_dau_hoc_ky, h.ngay_ket_thuc AS ngay_ket_thuc_hoc_ky,
                       n.ma_nghiep_vu AS nam_hoc, ml.ma_mon_hoc, m.ten AS ten_mon_hoc,
                       m.hinh_thuc_danh_gia
                FROM mon_lop_hoc_ky ml
                JOIN lop_hoc l ON l.ma_dinh_danh = ml.ma_lop
                JOIN hoc_ky h ON h.ma_dinh_danh=ml.ma_hoc_ky
                JOIN nam_hoc n ON n.ma_dinh_danh=h.ma_nam_hoc
                JOIN mon_hoc m ON m.ma_dinh_danh=ml.ma_mon_hoc
                """);
        if (!office)
            sql.append(" JOIN phan_cong_giang_day pg ON pg.ma_mon_lop_hoc_ky = ml.ma_dinh_danh ");
        sql.append(" WHERE ml.ma_hoc_ky = ? AND l.ma_nam_hoc = h.ma_nam_hoc ");
        if (!office) {
            sql.append(" AND pg.ma_can_bo = ? ");
        }
        if (lop != null) {
            sql.append(" AND ml.ma_lop = ? ");
        }
        if (mon != null) {
            sql.append(" AND ml.ma_mon_hoc = ? ");
        }
        sql.append(" ORDER BY l.ten, m.ten");
        try (JdbcTransactionConnection c = connection();
                PreparedStatement ps = c.get().prepareStatement(sql.toString())) {
            int i = 1;
            ps.setLong(i++, hocKy);
            if (!office) ps.setLong(i++, canBo);
            if (lop != null) ps.setLong(i++, lop);
            if (mon != null) ps.setLong(i, mon);
            try (ResultSet rs = ps.executeQuery()) {
                List<PhamVi> rows = new ArrayList<>();
                while (rs.next()) rows.add(readPhamVi(rs));
                return rows;
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public List<Cot> layCotDiem(long id) {
        String sql =
                """
                SELECT cd.ma_dinh_danh AS ma_cot_diem, cdal.ma_dinh_danh AS ma_cot_diem_ap_dung_cho_lop,
                       cd.ma_nghiep_vu, cd.loai, kcd.dang_khoa
                FROM cot_diem_ap_dung_cho_lop cdal
                JOIN cot_diem cd ON cd.ma_dinh_danh=cdal.ma_cot_diem
                JOIN mon_lop_hoc_ky ml ON ml.ma_dinh_danh=cdal.ma_mon_lop_hoc_ky
                                      AND ml.ma_mon_hoc=cd.ma_mon_hoc AND ml.ma_hoc_ky=cd.ma_hoc_ky
                LEFT JOIN khoa_cot_diem kcd ON kcd.ma_cot_diem_ap_dung_cho_lop=cdal.ma_dinh_danh
                WHERE ml.ma_dinh_danh=? ORDER BY cd.ma_dinh_danh
                """;
        try (JdbcTransactionConnection c = connection();
                PreparedStatement ps = c.get().prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                List<Cot> out = new ArrayList<>();
                while (rs.next())
                    out.add(
                            new Cot(
                                    rs.getLong(1),
                                    rs.getLong(2),
                                    rs.getString(3),
                                    rs.getString(4),
                                    rs.getBoolean(5)));
                return out;
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public List<Dot> layDotNhapDiem(long hocKy) {
        String sql =
                """
                SELECT ma_dinh_danh,
                       ten,
                       ngay_bat_dau,
                       ngay_ket_thuc,
                       dang_khoa,
                       cho_phep_nhap_sau_han
                FROM dot_nhap_diem
                WHERE ma_hoc_ky = ?
                ORDER BY ngay_bat_dau, ma_dinh_danh
                """;
        try (JdbcTransactionConnection c = connection();
                PreparedStatement ps = c.get().prepareStatement(sql)) {
            ps.setLong(1, hocKy);
            try (ResultSet rs = ps.executeQuery()) {
                List<Dot> out = new ArrayList<>();
                while (rs.next())
                    out.add(
                            new Dot(
                                    rs.getLong(1),
                                    rs.getString(2),
                                    rs.getDate(3).toLocalDate(),
                                    rs.getDate(4).toLocalDate(),
                                    rs.getBoolean(5),
                                    rs.getBoolean(6)));
                return out;
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public boolean dotThuocHocKy(long dot, long hk) {
        return exists("SELECT 1 FROM dot_nhap_diem WHERE ma_dinh_danh=? AND ma_hoc_ky=?", dot, hk);
    }

    @Override
    public List<Long> layCotMoTrongDot(long dot) {
        String sql = "SELECT ma_cot_diem FROM cot_diem_mo_trong_dot WHERE ma_dot_nhap_diem=?";
        try (JdbcTransactionConnection c = connection();
                PreparedStatement ps = c.get().prepareStatement(sql)) {
            ps.setLong(1, dot);
            try (ResultSet rs = ps.executeQuery()) {
                List<Long> out = new ArrayList<>();
                while (rs.next()) out.add(rs.getLong(1));
                return out;
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public Map<Long, List<Long>> layCotMoTrongCacDot(List<Long> dots) {
        if (dots.isEmpty()) return Map.of();
        String sql =
                """
                SELECT ma_dot_nhap_diem, ma_cot_diem
                FROM cot_diem_mo_trong_dot
                WHERE ma_dot_nhap_diem IN (%s)
                ORDER BY ma_dot_nhap_diem, ma_cot_diem
                """
                        .formatted(marks(dots.size()));
        try (JdbcTransactionConnection c = connection();
                PreparedStatement ps = c.get().prepareStatement(sql)) {
            for (int i = 0; i < dots.size(); i++) ps.setLong(i + 1, dots.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                Map<Long, List<Long>> out = new HashMap<>();
                while (rs.next())
                    out.computeIfAbsent(rs.getLong(1), ignored -> new ArrayList<>())
                            .add(rs.getLong(2));
                return out;
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public List<HocSinhDong> layHocSinh(long lop, long nam, long hk, long mon, LocalDate ngay) {
        String sql =
                """
                SELECT h.ma_dinh_danh AS ma_ho_so, s.ma_dinh_danh AS ma_hoc_sinh,
                       s.ma_nghiep_vu, s.ho_ten, dk.trang_thai, dk.can_cu
                FROM lich_su_xep_lop hs
                JOIN ho_so_hoc_sinh_theo_nam h ON h.ma_dinh_danh=hs.ma_ho_so_hoc_sinh_theo_nam
                JOIN hoc_sinh s ON s.ma_dinh_danh=h.ma_hoc_sinh
                LEFT JOIN dang_ky_hoc_mon dk ON dk.ma_ho_so_hoc_sinh_theo_nam=h.ma_dinh_danh
                    AND dk.ma_hoc_ky=? AND dk.ma_mon_hoc=?
                WHERE hs.ma_lop=? AND h.ma_nam_hoc=? AND hs.ngay_bat_dau<=?
                  AND (hs.ngay_ket_thuc IS NULL OR ?<hs.ngay_ket_thuc)
                ORDER BY s.ho_ten,h.ma_dinh_danh
                """;
        try (JdbcTransactionConnection connection = connection();
                PreparedStatement statement = connection.get().prepareStatement(sql)) {
            statement.setLong(1, hk);
            statement.setLong(2, mon);
            statement.setLong(3, lop);
            statement.setLong(4, nam);
            statement.setDate(5, java.sql.Date.valueOf(ngay));
            statement.setDate(6, java.sql.Date.valueOf(ngay));
            try (ResultSet result = statement.executeQuery()) {
                List<HocSinhDong> rows = new ArrayList<>();
                while (result.next()) {
                    rows.add(
                            new HocSinhDong(
                                    result.getLong("ma_ho_so"),
                                    result.getLong("ma_hoc_sinh"),
                                    result.getString("ma_nghiep_vu"),
                                    result.getString("ho_ten"),
                                    result.getString("trang_thai"),
                                    result.getString("can_cu")));
                }
                return rows;
            }
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public Map<KhoaDiem, Diem> layDiem(List<Long> students, List<Long> columns) {
        if (students.isEmpty() || columns.isEmpty()) return Map.of();
        String sql =
                DIEM_SELECT
                        + """
                         WHERE ma_ho_so_hoc_sinh_theo_nam IN (%s)
                           AND ma_cot_diem IN (%s)
                         """
                                .formatted(marks(students.size()), marks(columns.size()));
        Map<KhoaDiem, Diem> out = new HashMap<>();
        try (JdbcTransactionConnection c = connection();
                PreparedStatement ps = c.get().prepareStatement(sql)) {
            int i = 1;
            for (Long id : students) ps.setLong(i++, id);
            for (Long id : columns) ps.setLong(i++, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Diem d = readDiem(rs);
                    out.put(new KhoaDiem(d.maHoSo(), d.maCot()), d);
                }
                return out;
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public Optional<Diem> layDiem(long student, long column) {
        String sql = DIEM_SELECT + " WHERE ma_ho_so_hoc_sinh_theo_nam = ? AND ma_cot_diem = ?";
        try (JdbcTransactionConnection c = connection();
                PreparedStatement ps = c.get().prepareStatement(sql)) {
            ps.setLong(1, student);
            ps.setLong(2, column);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(readDiem(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public Optional<Diem> timDiem(Long id) {
        String sql = DIEM_SELECT + " WHERE ma_dinh_danh = ?";
        try (JdbcTransactionConnection c = connection();
                PreparedStatement ps = c.get().prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(readDiem(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public void taoDiem(Diem d) {
        String sql =
                """
                INSERT INTO diem_hoc_sinh (
                    phien_ban,
                    ma_ho_so_hoc_sinh_theo_nam,
                    ma_cot_diem,
                    ma_mon_lop_hoc_ky,
                    ma_dot_nhap_diem,
                    diem_so_nhan_10,
                    ket_qua_dat_hoac_chua_dat,
                    ghi_chu
                )
                VALUES (1, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (JdbcTransactionConnection c = connection();
                PreparedStatement ps = c.get().prepareStatement(sql)) {
            bindDiem(ps, d, 1);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public boolean capNhatDiem(Diem d, int version) {
        String sql =
                """
                UPDATE diem_hoc_sinh
                SET diem_so_nhan_10 = ?,
                    ket_qua_dat_hoac_chua_dat = ?,
                    ghi_chu = ?,
                    ma_mon_lop_hoc_ky = ?,
                    ma_dot_nhap_diem = ?,
                    phien_ban = phien_ban + 1
                WHERE ma_ho_so_hoc_sinh_theo_nam = ?
                  AND ma_cot_diem = ?
                  AND phien_ban = ?
                """;
        try (JdbcTransactionConnection c = connection();
                PreparedStatement ps = c.get().prepareStatement(sql)) {
            ps.setObject(1, d.diemSoNhan10());
            ps.setString(2, d.ketQua());
            ps.setString(3, d.ghiChu());
            ps.setLong(4, d.maMonLopHocKy());
            ps.setLong(5, d.maDotNhapDiem());
            ps.setLong(6, d.maHoSo());
            ps.setLong(7, d.maCot());
            ps.setInt(8, version);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public boolean phanCongGiangDay(long cb, long ml) {
        return exists(
                "SELECT 1 FROM phan_cong_giang_day WHERE ma_can_bo=? AND ma_mon_lop_hoc_ky=?",
                cb,
                ml);
    }

    @Override
    public boolean phanCongChuNhiem(long cb, long lop, long hk) {
        return exists(
                "SELECT 1 FROM phan_cong_chu_nhiem WHERE ma_can_bo=? AND ma_lop=? AND ma_hoc_ky=?",
                cb,
                lop,
                hk);
    }

    @Override
    public boolean hoSoThuocLop(long hs, long nam, long lop, LocalDate day) {
        return exists(
                """
                SELECT 1
                FROM lich_su_xep_lop x
                JOIN ho_so_hoc_sinh_theo_nam h
                  ON h.ma_dinh_danh = x.ma_ho_so_hoc_sinh_theo_nam
                WHERE x.ma_ho_so_hoc_sinh_theo_nam = ?
                  AND h.ma_nam_hoc = ?
                  AND x.ma_lop = ?
                  AND x.ngay_bat_dau <= ?
                  AND (x.ngay_ket_thuc IS NULL OR ? < x.ngay_ket_thuc)
                """,
                hs,
                nam,
                lop,
                java.sql.Date.valueOf(day),
                java.sql.Date.valueOf(day));
    }

    @Override
    public boolean dangKyMonActive(long hs, long hk, long mon) {
        return exists(
                "SELECT 1 FROM dang_ky_hoc_mon WHERE ma_ho_so_hoc_sinh_theo_nam=? AND ma_hoc_ky=? AND ma_mon_hoc=? AND trang_thai='ACTIVE'",
                hs,
                hk,
                mon);
    }

    @Override
    public Optional<String> trangThaiDangKyMon(long hs, long hk, long mon) {
        String sql =
                "SELECT trang_thai FROM dang_ky_hoc_mon WHERE ma_ho_so_hoc_sinh_theo_nam=? AND ma_hoc_ky=? AND ma_mon_hoc=?";
        try (JdbcTransactionConnection c = connection();
                PreparedStatement ps = c.get().prepareStatement(sql)) {
            ps.setLong(1, hs);
            ps.setLong(2, hk);
            ps.setLong(3, mon);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getString(1)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public boolean ketChuyenDaApDung(long hs) {
        return exists(
                "SELECT 1 FROM ket_chuyen_nam_hoc WHERE ma_ho_so_nam_nguon=? AND trang_thai='APPLIED'",
                hs);
    }

    @Override
    public void danhDauTongHopStale(long hs, long lop, String stage) {
        String sql =
                """
                UPDATE ket_qua_tong_hop
                SET trang_thai = 'STALE',
                    phien_ban = phien_ban + 1
                WHERE ma_ho_so_hoc_sinh_theo_nam = ?
                  AND ma_lop = ?
                  AND giai_doan_tong_hop = ?
                  AND trang_thai IN ('DRAFT', 'FINAL')
                """;
        try (JdbcTransactionConnection c = connection();
                PreparedStatement ps = c.get().prepareStatement(sql)) {
            ps.setLong(1, hs);
            ps.setLong(2, lop);
            ps.setString(3, stage);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    private boolean exists(String sql, Object... values) {
        try (JdbcTransactionConnection c = connection();
                PreparedStatement ps = c.get().prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) ps.setObject(i + 1, values[i]);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    private PhamVi readPhamVi(ResultSet rs) throws SQLException {
        return new PhamVi(
                rs.getLong("ma_mon_lop_hoc_ky"),
                rs.getLong("ma_lop"),
                rs.getString("ten_lop"),
                rs.getLong("ma_hoc_ky"),
                rs.getInt("so_thu_tu_hoc_ky"),
                rs.getLong("ma_nam_hoc"),
                rs.getString("nam_hoc"),
                rs.getLong("ma_mon_hoc"),
                rs.getString("ten_mon_hoc"),
                rs.getString("hinh_thuc_danh_gia"),
                rs.getDate("ngay_bat_dau_hoc_ky").toLocalDate(),
                rs.getDate("ngay_ket_thuc_hoc_ky").toLocalDate());
    }

    private Diem readDiem(ResultSet rs) throws SQLException {
        int raw = rs.getInt("diem_so_nhan_10");
        Integer score = rs.wasNull() ? null : raw;
        return new Diem(
                rs.getLong("ma_dinh_danh"),
                rs.getLong("ma_ho_so_hoc_sinh_theo_nam"),
                rs.getLong("ma_cot_diem"),
                rs.getLong("ma_mon_lop_hoc_ky"),
                rs.getLong("ma_dot_nhap_diem"),
                score,
                rs.getString("ket_qua_dat_hoac_chua_dat"),
                rs.getString("ghi_chu"),
                rs.getInt("phien_ban"));
    }

    private void bindDiem(PreparedStatement ps, Diem d, int i) throws SQLException {
        ps.setLong(i++, d.maHoSo());
        ps.setLong(i++, d.maCot());
        ps.setLong(i++, d.maMonLopHocKy());
        ps.setLong(i++, d.maDotNhapDiem());
        ps.setObject(i++, d.diemSoNhan10());
        ps.setString(i++, d.ketQua());
        ps.setString(i, d.ghiChu());
    }

    private static String marks(int count) {
        return String.join(",", Collections.nCopies(count, "?"));
    }

    private JdbcTransactionConnection connection() {
        return new JdbcTransactionConnection(dataSource);
    }

    private RuntimeException failure(SQLException exception) {
        if (exception.getErrorCode() == 1062) {
            return new DuplicateKeyException("Ô điểm đã tồn tại", exception);
        }
        return new DataAccessResourceFailureException("Không thể truy cập sổ điểm", exception);
    }
}
