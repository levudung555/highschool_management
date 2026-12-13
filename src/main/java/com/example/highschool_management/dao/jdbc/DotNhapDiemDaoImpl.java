package com.example.highschool_management.dao.jdbc;

import com.example.highschool_management.dao.DotNhapDiemDao;
import com.example.highschool_management.dto.request.LocDotNhapDiemRequest;
import com.example.highschool_management.dto.response.CotDiemResponse;
import com.example.highschool_management.enums.LoaiCotDiem;
import com.example.highschool_management.mapper.DotNhapDiemMapper.CotDiemMonHocRow;
import com.example.highschool_management.model.DotNhapDiem;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import javax.sql.DataSource;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Repository;

@Repository
public class DotNhapDiemDaoImpl implements DotNhapDiemDao {
    private final DataSource dataSource;

    public DotNhapDiemDaoImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public boolean hocKyTonTai(long id) {
        return exists("SELECT 1 FROM hoc_ky WHERE ma_dinh_danh=?", id);
    }

    @Override
    public boolean tenDaTonTai(long maHocKy, String ten, Long boQuaId) {
        String sql =
                "SELECT 1 FROM dot_nhap_diem WHERE ma_hoc_ky=? AND ten=?"
                        + (boQuaId == null ? "" : " AND ma_dinh_danh<>?")
                        + " LIMIT 1";
        try (JdbcTransactionConnection holder = connection();
                PreparedStatement ps = holder.get().prepareStatement(sql)) {
            ps.setLong(1, maHocKy);
            ps.setString(2, ten);
            if (boQuaId != null) ps.setLong(3, boQuaId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public DotNhapDiem tao(DotNhapDiem d) {
        String sql =
                """
                INSERT INTO dot_nhap_diem
                    (phien_ban, ma_hoc_ky, ten, ngay_bat_dau, ngay_ket_thuc, dang_khoa, cho_phep_nhap_sau_han)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (JdbcTransactionConnection holder = connection();
                PreparedStatement statement =
                        holder.get().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, d.getPhien_ban());
            statement.setLong(2, d.getMa_hoc_ky());
            statement.setString(3, d.getTen());
            statement.setDate(4, java.sql.Date.valueOf(d.getNgay_bat_dau()));
            statement.setDate(5, java.sql.Date.valueOf(d.getNgay_ket_thuc()));
            statement.setBoolean(6, d.getDang_khoa());
            statement.setBoolean(7, d.getCho_phep_nhap_sau_han());
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Không tạo được đợt nhập điểm");
            }
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Database không trả khóa chính cho đợt vừa tạo");
                }
                d.setMa_dinh_danh(keys.getInt(1));
            }
            return d;
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public Optional<DotNhapDiem> timTheoId(long id, boolean khoaDong) {
        String sql =
                """
                SELECT ma_dinh_danh, phien_ban, ma_hoc_ky, ten, ngay_bat_dau, ngay_ket_thuc,
                       dang_khoa, cho_phep_nhap_sau_han
                FROM dot_nhap_diem
                WHERE ma_dinh_danh = ?
                """
                        + (khoaDong ? " FOR UPDATE" : "");
        try (JdbcTransactionConnection holder = connection();
                PreparedStatement statement = holder.get().prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(readDot(result)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public boolean capNhatNeuDungPhienBan(DotNhapDiem d, int phienBanCu) {
        String sql =
                """
                UPDATE dot_nhap_diem
                SET phien_ban = phien_ban + 1,
                    ten = ?,
                    ngay_bat_dau = ?,
                    ngay_ket_thuc = ?,
                    dang_khoa = ?,
                    cho_phep_nhap_sau_han = ?
                WHERE ma_dinh_danh = ?
                  AND phien_ban = ?
                """;
        try (JdbcTransactionConnection holder = connection();
                PreparedStatement ps = holder.get().prepareStatement(sql)) {
            ps.setString(1, d.getTen());
            ps.setDate(2, java.sql.Date.valueOf(d.getNgay_bat_dau()));
            ps.setDate(3, java.sql.Date.valueOf(d.getNgay_ket_thuc()));
            ps.setBoolean(4, d.getDang_khoa());
            ps.setBoolean(5, d.getCho_phep_nhap_sau_han());
            ps.setInt(6, d.getMa_dinh_danh());
            ps.setInt(7, phienBanCu);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public List<Long> layIdCotDiem(long id) {
        String sql =
                """
                SELECT ma_cot_diem
                FROM cot_diem_mo_trong_dot
                WHERE ma_dot_nhap_diem = ?
                ORDER BY ma_cot_diem
                """;
        List<Long> out = new ArrayList<>();
        try (JdbcTransactionConnection holder = connection();
                PreparedStatement ps = holder.get().prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(rs.getLong(1));
            }
            return out;
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public List<Long> layIdCotDiemTheoDanhSach(List<Long> ids) {
        if (ids.isEmpty()) return List.of();
        String sql =
                "SELECT ma_dinh_danh FROM cot_diem WHERE ma_dinh_danh IN ("
                        + marks(ids.size())
                        + ")";
        return queryId(sql, ids);
    }

    @Override
    public List<Long> layIdCotDiemKhongThuocHocKy(List<Long> ids, long hocKy) {
        if (ids.isEmpty()) return List.of();
        String sql =
                "SELECT ma_dinh_danh FROM cot_diem WHERE ma_dinh_danh IN ("
                        + marks(ids.size())
                        + ") AND ma_hoc_ky<>?";
        try (JdbcTransactionConnection holder = connection();
                PreparedStatement ps = holder.get().prepareStatement(sql)) {
            int i = 1;
            for (Long id : ids) ps.setLong(i++, id);
            ps.setLong(i, hocKy);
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
    public void themCotDiem(long dotId, List<Long> ids) {
        if (ids.isEmpty()) return;
        String sql =
                """
                INSERT INTO cot_diem_mo_trong_dot (
                    phien_ban,
                    ma_dot_nhap_diem,
                    ma_cot_diem
                )
                VALUES (1, ?, ?)
                """;
        try (JdbcTransactionConnection holder = connection();
                PreparedStatement ps = holder.get().prepareStatement(sql)) {
            for (Long id : ids) {
                ps.setLong(1, dotId);
                ps.setLong(2, id);
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public void xoaCotDiemKhongNamTrongDanhSach(long dotId, List<Long> ids) {
        String sql =
                "DELETE FROM cot_diem_mo_trong_dot WHERE ma_dot_nhap_diem=?"
                        + (ids.isEmpty()
                                ? ""
                                : " AND ma_cot_diem NOT IN (" + marks(ids.size()) + ")");
        try (JdbcTransactionConnection holder = connection();
                PreparedStatement ps = holder.get().prepareStatement(sql)) {
            ps.setLong(1, dotId);
            int i = 2;
            for (Long id : ids) ps.setLong(i++, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public long demDotNhapDiem(LocDotNhapDiemRequest f, LocalDate today) {
        SqlFilter filter = filter(f, today);
        String sql =
                """
                SELECT COUNT(*)
                FROM dot_nhap_diem d
                WHERE %s
                """
                        .formatted(filter.where());
        try (JdbcTransactionConnection h = connection();
                PreparedStatement ps = h.get().prepareStatement(sql)) {
            bind(ps, filter.values());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public List<DotNhapDiem> timDanhSach(LocDotNhapDiemRequest f, LocalDate today, int offset) {
        SqlFilter filter = filter(f, today);
        String sql =
                """
                SELECT d.ma_dinh_danh,
                       d.phien_ban,
                       d.ma_hoc_ky,
                       d.ten,
                       d.ngay_bat_dau,
                       d.ngay_ket_thuc,
                       d.dang_khoa,
                       d.cho_phep_nhap_sau_han
                FROM dot_nhap_diem d
                WHERE %s
                ORDER BY d.ma_dinh_danh DESC
                LIMIT ? OFFSET ?
                """
                        .formatted(filter.where());
        try (JdbcTransactionConnection h = connection();
                PreparedStatement ps = h.get().prepareStatement(sql)) {
            int next = bind(ps, filter.values());
            ps.setInt(next++, f.getKichThuoc());
            ps.setInt(next, offset);
            try (ResultSet rs = ps.executeQuery()) {
                List<DotNhapDiem> out = new ArrayList<>();
                while (rs.next()) out.add(readDot(rs));
                return out;
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public List<Integer> demCotDiemTheoDot(List<Long> ids) {
        if (ids.isEmpty()) return List.of();
        String sql =
                """
                SELECT ma_dot_nhap_diem, COUNT(*)
                FROM cot_diem_mo_trong_dot
                WHERE ma_dot_nhap_diem IN (%s)
                GROUP BY ma_dot_nhap_diem
                """
                        .formatted(marks(ids.size()));
        try (JdbcTransactionConnection h = connection();
                PreparedStatement ps = h.get().prepareStatement(sql)) {
            bind(ps, ids);
            try (ResultSet rs = ps.executeQuery()) {
                Map<Long, Integer> counts = new HashMap<>();
                while (rs.next()) counts.put(rs.getLong(1), rs.getInt(2));
                List<Integer> out = new ArrayList<>();
                for (Long id : ids) out.add(counts.getOrDefault(id, 0));
                return out;
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public Optional<DotNhapDiemChiTietData> timChiTiet(long id) {
        String sql =
                """
            SELECT d.ma_dinh_danh,d.phien_ban,d.ma_hoc_ky,d.ten,d.ngay_bat_dau,d.ngay_ket_thuc,d.dang_khoa,d.cho_phep_nhap_sau_han,
                   h.ma_nam_hoc,n.ma_nghiep_vu,h.so_thu_tu_hoc_ky,m.ma_dinh_danh AS ma_mon_hoc,m.ten AS ten_mon_hoc,
                   c.ma_dinh_danh AS ma_cot_diem,c.ma_nghiep_vu AS ma_nghiep_vu_cot,c.loai
            FROM dot_nhap_diem d JOIN hoc_ky h ON h.ma_dinh_danh=d.ma_hoc_ky
            JOIN nam_hoc n ON n.ma_dinh_danh=h.ma_nam_hoc
            LEFT JOIN cot_diem_mo_trong_dot md ON md.ma_dot_nhap_diem=d.ma_dinh_danh
            LEFT JOIN cot_diem c ON c.ma_dinh_danh=md.ma_cot_diem
            LEFT JOIN mon_hoc m ON m.ma_dinh_danh=c.ma_mon_hoc
            WHERE d.ma_dinh_danh=? ORDER BY m.ma_dinh_danh,c.ma_dinh_danh
            """;
        try (JdbcTransactionConnection h = connection();
                PreparedStatement ps = h.get().prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                DotNhapDiem dotNhapDiem = readDot(rs);
                Long maNamHoc = rs.getLong("ma_nam_hoc");
                String namHoc = rs.getString("ma_nghiep_vu");
                Integer soThuTuHocKy = rs.getInt("so_thu_tu_hoc_ky");
                List<CotDiemMonHocRow> cotDiemRows = new ArrayList<>();

                do {
                    long maMonHoc = rs.getLong("ma_mon_hoc");
                    if (rs.wasNull()) {
                        continue;
                    }

                    long maCotDiem = rs.getLong("ma_cot_diem");
                    Long maCotDiemNullable = rs.wasNull() ? null : maCotDiem;
                    String maNghiepVuCotDiem =
                            maCotDiemNullable == null ? null : rs.getString("ma_nghiep_vu_cot");
                    String loaiCotDiem = maCotDiemNullable == null ? null : rs.getString("loai");

                    cotDiemRows.add(
                            new CotDiemMonHocRow(
                                    maMonHoc,
                                    rs.getString("ten_mon_hoc"),
                                    maCotDiemNullable,
                                    maNghiepVuCotDiem,
                                    loaiCotDiem == null ? null : LoaiCotDiem.valueOf(loaiCotDiem)));
                } while (rs.next());

                return Optional.of(
                        new DotNhapDiemChiTietData(
                                dotNhapDiem, maNamHoc, namHoc, soThuTuHocKy, cotDiemRows));
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public boolean cotDiemTonTai(long id) {
        return exists("SELECT 1 FROM cot_diem WHERE ma_dinh_danh=?", id);
    }

    @Override
    public List<CotDiemResponse> layDanhSachCotDiem(long hk, LoaiCotDiem loai) {
        String sql =
                "SELECT ma_dinh_danh,ma_nghiep_vu,loai FROM cot_diem WHERE ma_hoc_ky=? AND loai=? ORDER BY ma_dinh_danh";
        try (JdbcTransactionConnection h = connection();
                PreparedStatement ps = h.get().prepareStatement(sql)) {
            ps.setLong(1, hk);
            ps.setString(2, loai.name());
            try (ResultSet rs = ps.executeQuery()) {
                List<CotDiemResponse> out = new ArrayList<>();
                while (rs.next())
                    out.add(
                            CotDiemResponse.builder()
                                    .maDinhDanh(rs.getLong(1))
                                    .maNghiepVu(rs.getString(2))
                                    .loai(LoaiCotDiem.valueOf(rs.getString(3)))
                                    .build());
                return out;
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public boolean cotDiemCungHocKy(long id, long hk) {
        try (JdbcTransactionConnection h = connection();
                PreparedStatement ps =
                        h.get()
                                .prepareStatement(
                                        "SELECT 1 FROM cot_diem WHERE ma_dinh_danh=? AND ma_hoc_ky=?")) {
            ps.setLong(1, id);
            ps.setLong(2, hk);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public boolean cotDiemThuocDot(long dot, long cot) {
        try (JdbcTransactionConnection h = connection();
                PreparedStatement ps =
                        h.get()
                                .prepareStatement(
                                        "SELECT 1 FROM cot_diem_mo_trong_dot WHERE ma_dot_nhap_diem=? AND ma_cot_diem=?")) {
            ps.setLong(1, dot);
            ps.setLong(2, cot);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public List<Long> layCotDiemKhongThuocDot(long dot, List<Long> cols) {
        if (cols.isEmpty()) return List.of();
        String sql =
                """
                SELECT x.ma_dinh_danh
                FROM cot_diem x
                LEFT JOIN cot_diem_mo_trong_dot m
                  ON m.ma_cot_diem = x.ma_dinh_danh
                 AND m.ma_dot_nhap_diem = ?
                WHERE x.ma_dinh_danh IN (%s)
                  AND m.ma_cot_diem IS NULL
                """
                        .formatted(marks(cols.size()));
        try (JdbcTransactionConnection h = connection();
                PreparedStatement ps = h.get().prepareStatement(sql)) {
            ps.setLong(1, dot);
            int i = 2;
            for (Long id : cols) ps.setLong(i++, id);
            try (ResultSet rs = ps.executeQuery()) {
                List<Long> out = new ArrayList<>();
                while (rs.next()) out.add(rs.getLong(1));
                return out;
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    private boolean exists(String sql, long value) {
        try (JdbcTransactionConnection h = connection();
                PreparedStatement ps = h.get().prepareStatement(sql)) {
            ps.setLong(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    private List<Long> queryId(String sql, List<Long> ids) {
        try (JdbcTransactionConnection h = connection();
                PreparedStatement ps = h.get().prepareStatement(sql)) {
            bind(ps, ids);
            try (ResultSet rs = ps.executeQuery()) {
                List<Long> out = new ArrayList<>();
                while (rs.next()) out.add(rs.getLong(1));
                return out;
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    private static DotNhapDiem readDot(ResultSet rs) throws SQLException {
        DotNhapDiem d = new DotNhapDiem();
        d.setMa_dinh_danh(rs.getInt("ma_dinh_danh"));
        d.setPhien_ban(rs.getInt("phien_ban"));
        d.setMa_hoc_ky(rs.getInt("ma_hoc_ky"));
        d.setTen(rs.getString("ten"));
        d.setNgay_bat_dau(rs.getDate("ngay_bat_dau").toLocalDate());
        d.setNgay_ket_thuc(rs.getDate("ngay_ket_thuc").toLocalDate());
        d.setDang_khoa(rs.getBoolean("dang_khoa"));
        d.setCho_phep_nhap_sau_han(rs.getBoolean("cho_phep_nhap_sau_han"));
        return d;
    }

    private static String marks(int count) {
        return String.join(",", Collections.nCopies(count, "?"));
    }

    private static int bind(PreparedStatement ps, List<?> values) throws SQLException {
        int i = 1;
        for (Object v : values) ps.setObject(i++, v);
        return i;
    }

    private record SqlFilter(String where, List<Object> values) {}

    private SqlFilter filter(LocDotNhapDiemRequest f, LocalDate today) {
        List<String> clauses = new ArrayList<>();
        List<Object> values = new ArrayList<>();
        if (f.getMaHocKy() != null) {
            clauses.add("d.ma_hoc_ky=?");
            values.add(f.getMaHocKy());
        }
        if (f.getTuKhoa() != null && !f.getTuKhoa().isBlank()) {
            clauses.add("LOWER(d.ten) LIKE ?");
            values.add("%" + f.getTuKhoa().trim().toLowerCase(Locale.ROOT) + "%");
        }
        if (f.getTrangThai() != null) {
            String s =
                    switch (f.getTrangThai()) {
                        case DA_KHOA -> "d.dang_khoa=1";
                        case CHUA_BAT_DAU -> "d.dang_khoa=0 AND d.ngay_bat_dau>?";
                        case DANG_MO ->
                                "d.dang_khoa=0 AND d.ngay_bat_dau<=? AND d.ngay_ket_thuc>=?";
                        case NHAP_SAU_HAN ->
                                "d.dang_khoa=0 AND d.ngay_ket_thuc<? AND d.cho_phep_nhap_sau_han=1";
                        case HET_HAN ->
                                "d.dang_khoa=0 AND d.ngay_ket_thuc<? AND d.cho_phep_nhap_sau_han=0";
                    };
            clauses.add(s);
            switch (f.getTrangThai()) {
                case CHUA_BAT_DAU -> values.add(today);
                case DANG_MO -> {
                    values.add(today);
                    values.add(today);
                }
                case HET_HAN, NHAP_SAU_HAN -> values.add(today);
                default -> {}
            }
        }
        return new SqlFilter(clauses.isEmpty() ? "1=1" : String.join(" AND ", clauses), values);
    }

    private JdbcTransactionConnection connection() {
        return new JdbcTransactionConnection(dataSource);
    }

    private static DataAccessResourceFailureException failure(SQLException e) {
        return new DataAccessResourceFailureException(
                "Không thể truy cập dữ liệu đợt nhập điểm", e);
    }
}
