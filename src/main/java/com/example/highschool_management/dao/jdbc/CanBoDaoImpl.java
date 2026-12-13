package com.example.highschool_management.dao.jdbc;

import com.example.highschool_management.dao.CanBoDao;
import com.example.highschool_management.model.CanBo;
import com.example.highschool_management.utils.JDBCConnection;
import java.sql.*;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class CanBoDaoImpl implements CanBoDao {
    @Override
    public Optional<CanBo> findByMaNghiepVu(String ma) {
        String sql =
                "SELECT ma_dinh_danh, phien_ban, ma_nghiep_vu, ho_ten FROM can_bo WHERE ma_nghiep_vu = ? LIMIT 1";
        try (Connection conn = JDBCConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ma);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    CanBo cb = new CanBo();
                    cb.setMa_dinh_danh(rs.getInt("ma_dinh_danh"));
                    cb.setPhien_ban(rs.getInt("phien_ban"));
                    cb.setMa_nghiep_vu(rs.getString("ma_nghiep_vu"));
                    cb.setHo_ten(rs.getString("ho_ten"));
                    return Optional.of(cb);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi tìm cán bộ", e);
        }
        return Optional.empty();
    }

    @Override
    public CanBo save(CanBo cb) {
        String sql = "INSERT INTO can_bo(phien_ban, ma_nghiep_vu, ho_ten) VALUES (1, ?, ?)";
        try (Connection conn = JDBCConnection.getConnection();
                PreparedStatement ps =
                        conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, cb.getMa_nghiep_vu());
            ps.setString(2, cb.getHo_ten());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) cb.setMa_dinh_danh(rs.getInt(1));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi lưu cán bộ", e);
        }
        return cb;
    }
}
