package com.example.highschool_management.dao.jdbc;

import com.example.highschool_management.dao.KhoaDuLieuDao;
import com.example.highschool_management.enums.LoaiCotDiem;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;
import javax.sql.DataSource;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

@Repository
public class KhoaDuLieuDaoImpl implements KhoaDuLieuDao {
    private final DataSource dataSource;

    public KhoaDuLieuDaoImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public boolean lopTonTai(long maLop) {
        return exists("SELECT 1 FROM lop_hoc WHERE ma_dinh_danh = ?", maLop);
    }

    @Override
    public boolean hocKyTonTai(long maHocKy) {
        return exists("SELECT 1 FROM hoc_ky WHERE ma_dinh_danh = ?", maHocKy);
    }

    @Override
    public boolean lopVaHocKyCungNamHoc(long maLop, long maHocKy) {
        String sql =
                """
                SELECT 1
                FROM lop_hoc l
                JOIN hoc_ky h ON h.ma_nam_hoc = l.ma_nam_hoc
                WHERE l.ma_dinh_danh = ?
                  AND h.ma_dinh_danh = ?
                """;
        try (JdbcTransactionConnection connection = connection();
                PreparedStatement statement = connection.get().prepareStatement(sql)) {
            statement.setLong(1, maLop);
            statement.setLong(2, maHocKy);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public Optional<ThongTinLopHocKy> layThongTinLopHocKy(long maLop, long maHocKy) {
        String sql =
                """
                SELECT n.ma_dinh_danh AS ma_nam_hoc,
                       n.ma_nghiep_vu AS nam_hoc,
                       h.ma_dinh_danh AS ma_hoc_ky,
                       h.so_thu_tu_hoc_ky,
                       l.ma_dinh_danh AS ma_lop,
                       l.ten AS ten_lop
                FROM lop_hoc l
                JOIN nam_hoc n ON n.ma_dinh_danh = l.ma_nam_hoc
                JOIN hoc_ky h ON h.ma_nam_hoc = l.ma_nam_hoc
                WHERE l.ma_dinh_danh = ?
                  AND h.ma_dinh_danh = ?
                """;
        try (JdbcTransactionConnection connection = connection();
                PreparedStatement statement = connection.get().prepareStatement(sql)) {
            statement.setLong(1, maLop);
            statement.setLong(2, maHocKy);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(
                        new ThongTinLopHocKy(
                                resultSet.getLong("ma_nam_hoc"),
                                resultSet.getString("nam_hoc"),
                                resultSet.getLong("ma_hoc_ky"),
                                resultSet.getInt("so_thu_tu_hoc_ky"),
                                resultSet.getLong("ma_lop"),
                                resultSet.getString("ten_lop")));
            }
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public List<CotDiemKhoaData> layCotDiemTrongLopVaHocKy(long maLop, long maHocKy) {
        String sql =
                cotDiemSelect()
                        + """
                WHERE ml.ma_lop = ?
                  AND ml.ma_hoc_ky = ?
                ORDER BY mh.ma_dinh_danh, cd.ma_dinh_danh
                """;
        try (JdbcTransactionConnection connection = connection();
                PreparedStatement statement = connection.get().prepareStatement(sql)) {
            statement.setLong(1, maLop);
            statement.setLong(2, maHocKy);
            try (ResultSet resultSet = statement.executeQuery()) {
                return readCotDiemRows(resultSet);
            }
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public int demCotDiemApDungTonTai(List<Long> ids) {
        if (ids.isEmpty()) {
            return 0;
        }
        String sql =
                """
                SELECT COUNT(*)
                FROM cot_diem_ap_dung_cho_lop
                WHERE ma_dinh_danh IN (%s)
                """
                        .formatted(placeholders(ids.size()));
        try (JdbcTransactionConnection connection = connection();
                PreparedStatement statement = connection.get().prepareStatement(sql)) {
            bindLongs(statement, ids, 1);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public List<CotDiemKhoaData> layCotDiemKhoaTheoPhamVi(
            long maLop, long maHocKy, List<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        String sql =
                cotDiemSelect()
                        + """
                         WHERE ml.ma_lop = ?
                           AND ml.ma_hoc_ky = ?
                           AND cdal.ma_dinh_danh IN (%s)
                         ORDER BY mh.ma_dinh_danh, cd.ma_dinh_danh
                         """
                                .formatted(placeholders(ids.size()));
        try (JdbcTransactionConnection connection = connection();
                PreparedStatement statement = connection.get().prepareStatement(sql)) {
            statement.setLong(1, maLop);
            statement.setLong(2, maHocKy);
            bindLongs(statement, ids, 3);
            try (ResultSet resultSet = statement.executeQuery()) {
                return readCotDiemRows(resultSet);
            }
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public Map<Long, TrangThaiKhoaCotDiemData> layTrangThaiKhoaCotDiem(List<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        String sql =
                """
                SELECT ma_cot_diem_ap_dung_cho_lop, dang_khoa, phien_ban
                FROM khoa_cot_diem
                WHERE ma_cot_diem_ap_dung_cho_lop IN (
                """
                        + placeholders(ids.size())
                        + ")";
        Map<Long, TrangThaiKhoaCotDiemData> states = new HashMap<>();
        try (JdbcTransactionConnection connection = connection();
                PreparedStatement statement = connection.get().prepareStatement(sql)) {
            bindLongs(statement, ids, 1);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    states.put(
                            resultSet.getLong("ma_cot_diem_ap_dung_cho_lop"),
                            new TrangThaiKhoaCotDiemData(
                                    resultSet.getBoolean("dang_khoa"),
                                    resultSet.getInt("phien_ban")));
                }
            }
            return states;
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public void taoKhoaCotDiem(long maCotDiemApDungChoLop, boolean dangKhoa) {
        String sql =
                """
                INSERT INTO khoa_cot_diem
                    (phien_ban, ma_cot_diem_ap_dung_cho_lop, dang_khoa)
                VALUES (1, ?, ?)
                """;
        try (JdbcTransactionConnection connection = connection();
                PreparedStatement statement = connection.get().prepareStatement(sql)) {
            statement.setLong(1, maCotDiemApDungChoLop);
            statement.setBoolean(2, dangKhoa);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public boolean capNhatKhoaCotDiem(long maCotDiemApDungChoLop, int phienBan, boolean dangKhoa) {
        String sql =
                """
                UPDATE khoa_cot_diem
                SET dang_khoa = ?, phien_ban = phien_ban + 1
                WHERE ma_cot_diem_ap_dung_cho_lop = ?
                  AND phien_ban = ?
                """;
        try (JdbcTransactionConnection connection = connection();
                PreparedStatement statement = connection.get().prepareStatement(sql)) {
            statement.setBoolean(1, dangKhoa);
            statement.setLong(2, maCotDiemApDungChoLop);
            statement.setInt(3, phienBan);
            return statement.executeUpdate() == 1;
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public Optional<TrangThaiKhoaRenLuyenData> layTrangThaiKhoaRenLuyen(long maLop, long maHocKy) {
        String sql =
                """
                SELECT khoa_nhan_xet, khoa_muc_ren_luyen, phien_ban
                FROM khoa_danh_gia_ren_luyen
                WHERE ma_lop = ? AND ma_hoc_ky = ?
                """;
        try (JdbcTransactionConnection connection = connection();
                PreparedStatement statement = connection.get().prepareStatement(sql)) {
            statement.setLong(1, maLop);
            statement.setLong(2, maHocKy);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(
                        new TrangThaiKhoaRenLuyenData(
                                resultSet.getBoolean("khoa_nhan_xet"),
                                resultSet.getBoolean("khoa_muc_ren_luyen"),
                                resultSet.getInt("phien_ban")));
            }
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public void taoKhoaRenLuyen(
            long maLop, long maHocKy, boolean khoaNhanXet, boolean khoaMucRenLuyen) {
        String sql =
                """
                INSERT INTO khoa_danh_gia_ren_luyen
                    (phien_ban, ma_lop, ma_hoc_ky, khoa_nhan_xet, khoa_muc_ren_luyen)
                VALUES (1, ?, ?, ?, ?)
                """;
        try (JdbcTransactionConnection connection = connection();
                PreparedStatement statement = connection.get().prepareStatement(sql)) {
            statement.setLong(1, maLop);
            statement.setLong(2, maHocKy);
            statement.setBoolean(3, khoaNhanXet);
            statement.setBoolean(4, khoaMucRenLuyen);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public boolean capNhatKhoaRenLuyen(
            long maLop, long maHocKy, int phienBan, boolean khoaNhanXet, boolean khoaMucRenLuyen) {
        String sql =
                """
                UPDATE khoa_danh_gia_ren_luyen
                SET khoa_nhan_xet = ?,
                    khoa_muc_ren_luyen = ?,
                    phien_ban = phien_ban + 1
                WHERE ma_lop = ?
                  AND ma_hoc_ky = ?
                  AND phien_ban = ?
                """;
        try (JdbcTransactionConnection connection = connection();
                PreparedStatement statement = connection.get().prepareStatement(sql)) {
            statement.setBoolean(1, khoaNhanXet);
            statement.setBoolean(2, khoaMucRenLuyen);
            statement.setLong(3, maLop);
            statement.setLong(4, maHocKy);
            statement.setInt(5, phienBan);
            return statement.executeUpdate() == 1;
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    private String cotDiemSelect() {
        return """
                SELECT mh.ma_dinh_danh AS ma_mon_hoc,
                       mh.ten AS ten_mon_hoc,
                       cdal.ma_dinh_danh AS ma_cot_diem_ap_dung_cho_lop,
                       cd.ma_dinh_danh AS ma_cot_diem,
                       cd.ma_nghiep_vu,
                       cd.loai,
                       kcd.dang_khoa,
                       kcd.phien_ban
                FROM mon_lop_hoc_ky ml
                JOIN mon_hoc mh ON mh.ma_dinh_danh = ml.ma_mon_hoc
                JOIN cot_diem cd ON cd.ma_mon_hoc = ml.ma_mon_hoc
                                AND cd.ma_hoc_ky = ml.ma_hoc_ky
                JOIN cot_diem_ap_dung_cho_lop cdal
                  ON cdal.ma_mon_lop_hoc_ky = ml.ma_dinh_danh
                 AND cdal.ma_cot_diem = cd.ma_dinh_danh
                LEFT JOIN khoa_cot_diem kcd
                  ON kcd.ma_cot_diem_ap_dung_cho_lop = cdal.ma_dinh_danh
                """;
    }

    private List<CotDiemKhoaData> readCotDiemRows(ResultSet resultSet) throws SQLException {
        List<CotDiemKhoaData> rows = new ArrayList<>();
        while (resultSet.next()) {
            int phienBan = resultSet.getInt("phien_ban");
            Integer phienBanNullable = resultSet.wasNull() ? 0 : phienBan;
            boolean dangKhoa = resultSet.getBoolean("dang_khoa");
            Boolean dangKhoaNullable = resultSet.wasNull() ? false : dangKhoa;

            rows.add(
                    new CotDiemKhoaData(
                            resultSet.getLong("ma_mon_hoc"),
                            resultSet.getString("ten_mon_hoc"),
                            resultSet.getLong("ma_cot_diem_ap_dung_cho_lop"),
                            resultSet.getLong("ma_cot_diem"),
                            resultSet.getString("ma_nghiep_vu"),
                            LoaiCotDiem.valueOf(resultSet.getString("loai")),
                            dangKhoaNullable,
                            phienBanNullable));
        }
        return rows;
    }

    private boolean exists(String sql, long id) {
        try (JdbcTransactionConnection connection = connection();
                PreparedStatement statement = connection.get().prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    private void bindLongs(PreparedStatement statement, List<Long> values, int startIndex)
            throws SQLException {
        for (int index = 0; index < values.size(); index++) {
            statement.setLong(startIndex + index, values.get(index));
        }
    }

    private String placeholders(int count) {
        StringJoiner joiner = new StringJoiner(", ");
        for (int index = 0; index < count; index++) {
            joiner.add("?");
        }
        return joiner.toString();
    }

    private JdbcTransactionConnection connection() {
        return new JdbcTransactionConnection(dataSource);
    }

    private RuntimeException failure(SQLException exception) {
        if (exception.getErrorCode() == 1062) {
            return new DuplicateKeyException("Xung đột ràng buộc dữ liệu", exception);
        }
        return new DataAccessResourceFailureException("Không thể truy cập dữ liệu khóa", exception);
    }
}
