package com.example.highschool_management.dao.jdbc;

import com.example.highschool_management.dao.TaiKhoanDao;
import com.example.highschool_management.model.TaiKhoan;
import com.example.highschool_management.utils.JDBCConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import javax.sql.DataSource;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
@RequiredArgsConstructor
public class TaiKhoanDaoImpl implements TaiKhoanDao {
    private final DataSource dataSource;

    @Override
    public boolean existsByTenDangNhap(String tenDangNhap) {
        String sql =
                """
                SELECT 1
                FROM tai_khoan
                WHERE ten_dang_nhap = ?
                LIMIT 1
                """;

        try (Connection conn = JDBCConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, tenDangNhap);

            var rs = pstmt.executeQuery();

            return rs.next();

        } catch (SQLException e) {
            throw new RuntimeException("Lỗi kiểm tra tên đăng nhập", e);
        }
    }

    @Override
    public TaiKhoan save(TaiKhoan tk) {
        String sql =
                """
            INSERT INTO tai_khoan(phien_ban, ma_can_bo, ten_dang_nhap, mat_khau_da_bam, vai_tro, dang_hoat_dong)
            VALUES (?, ?, ?, ?, ?, ?)
            """;
        try (Connection conn = JDBCConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tk.getPhienBan() == null ? 1 : tk.getPhienBan());
            ps.setInt(2, tk.getMaCanBo());
            ps.setString(3, tk.getTenDangNhap());
            ps.setString(4, tk.getMatKhauDaBam());
            ps.setString(5, tk.getVaiTro());
            ps.setBoolean(6, tk.getDangHoatDong());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi lưu tài khoản", e);
        }
        return tk;
    }

    //    public TaiKhoan update(TaiKhoan taiKhoan) {
    //        String sql = """
    //                UPDATE tai_khoan
    //                SET phien_ban=? ,  ten_dang_nhap=?, mat_khau_da_bam=?,vai_tro=?,
    // dang_hoat_dong=?
    //                WHERE ma_can_bo=? and ma_can_bo=?
    //        """;
    //        try(Connection conn = JDBCConnection.getConnection();
    //        PreparedStatement pmst = conn.prepareStatement(sql)){
    //
    //            pmst.setInt(1, taiKhoan.getPhienBan());
    //            pmst.setString(2, taiKhoan.getTenDangNhap());
    //            pmst.setString(3, taiKhoan.getMatKhauDaBam());
    //            pmst.setString(4, taiKhoan.getVaiTro());
    //            pmst.
    //        }catch(SQLException e){
    //            throw new RuntimeException("Lỗi cập nhật tài khoản", e);
    //        }
    //        return taiKhoan;
    //    }

    @Override
    public Optional<TaiKhoan> findByTenDangNhap(String tenDangNhap) {
        String sql = "SELECT * FROM tai_khoan WHERE ten_dang_nhap = ? LIMIT 1";
        try (JdbcTransactionConnection connection = new JdbcTransactionConnection(dataSource);
                PreparedStatement ps = connection.get().prepareStatement(sql)) {
            ps.setString(1, tenDangNhap);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(
                            TaiKhoan.builder()
                                    .maDinhDanh(rs.getInt("ma_dinh_danh"))
                                    .phienBan(rs.getInt("phien_ban"))
                                    .maCanBo(rs.getInt("ma_can_bo"))
                                    .tenDangNhap(rs.getString("ten_dang_nhap"))
                                    .matKhauDaBam(rs.getString("mat_khau_da_bam"))
                                    .vaiTro(rs.getString("vai_tro"))
                                    .dangHoatDong(rs.getBoolean("dang_hoat_dong"))
                                    .build());
                }
            }
        } catch (SQLException e) {
            throw new DataAccessResourceFailureException("Lỗi tìm kiếm tài khoản", e);
        }
        return Optional.empty();
    }
}
