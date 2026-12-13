package com.example.highschool_management.dao.jdbc;

import com.example.highschool_management.dao.NhatKyThayDoiDao;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import javax.sql.DataSource;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Repository;

@Repository
public class NhatKyThayDoiDaoImpl implements NhatKyThayDoiDao {
    private final DataSource dataSource;

    public NhatKyThayDoiDaoImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void ghi(
            long taiKhoanId,
            Instant thoiDiemUtc,
            String loaiDoiTuong,
            String idDoiTuong,
            String thaoTac,
            String noiDungJson) {
        String sql =
                """
                INSERT INTO nhat_ky_thay_doi
                    (phien_ban, ma_tai_khoan_nguoi_thuc_hien, thoi_diem_ghi_utc, loai_doi_tuong,
                     khoa_dinh_danh_doi_tuong, thao_tac, noi_dung_thay_doi)
                VALUES (1, ?, ?, ?, ?, ?, ?)
                """;
        try (JdbcTransactionConnection h = new JdbcTransactionConnection(dataSource);
                PreparedStatement ps = h.get().prepareStatement(sql)) {
            ps.setLong(1, taiKhoanId);
            ps.setObject(2, chuyenSangNgayGioUtc(thoiDiemUtc));
            ps.setString(3, loaiDoiTuong);
            ps.setString(4, idDoiTuong);
            ps.setString(5, thaoTac);
            ps.setString(6, noiDungJson);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessResourceFailureException("Không thể ghi nhật ký thay đổi", e);
        }
    }

    @Override
    public void ghiTaiKhoanTheoTenDangNhap(
            String tenDangNhap,
            Instant thoiDiemUtc,
            String loaiDoiTuong,
            String idDoiTuong,
            String thaoTac,
            String noiDungJson) {
        String sql =
                """
                INSERT INTO nhat_ky_thay_doi
                    (phien_ban, ma_tai_khoan_nguoi_thuc_hien, thoi_diem_ghi_utc, loai_doi_tuong,
                     khoa_dinh_danh_doi_tuong, thao_tac, noi_dung_thay_doi)
                SELECT 1, ma_dinh_danh, ?, ?, ?, ?, ?
                FROM tai_khoan
                WHERE ten_dang_nhap = ?
                """;
        try (JdbcTransactionConnection h = new JdbcTransactionConnection(dataSource);
                PreparedStatement ps = h.get().prepareStatement(sql)) {
            ps.setObject(1, chuyenSangNgayGioUtc(thoiDiemUtc));
            ps.setString(2, loaiDoiTuong);
            ps.setString(3, idDoiTuong);
            ps.setString(4, thaoTac);
            ps.setString(5, noiDungJson);
            ps.setString(6, tenDangNhap);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Không tìm thấy tài khoản thực hiện");
            }
        } catch (SQLException e) {
            throw new DataAccessResourceFailureException("Không thể ghi nhật ký thay đổi", e);
        }
    }

    private LocalDateTime chuyenSangNgayGioUtc(Instant thoiDiem) {
        return LocalDateTime.ofInstant(thoiDiem, ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }
}
