package com.example.highschool_management.dao.jdbc;

import com.example.highschool_management.dao.InvalidatedTokenDao;
import com.example.highschool_management.model.InvalidToken;
import com.example.highschool_management.utils.JDBCConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import org.springframework.stereotype.Service;

@Service
public class InvalidatedTokenDaoImpl implements InvalidatedTokenDao {

    public boolean existsbyId(String id) {
        String sql = "SELECT EXISTS(SELECT 1 FROM invalid_token WHERE id = ?)";
        try (Connection conn = JDBCConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, id);
            var rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getBoolean(1);
            }
        } catch (Exception e) {
            throw new RuntimeException("Lỗi khi kiểm tra token vô hiệu", e);
        }
        return false;
    }

    public void save(InvalidToken invalidToken) {
        String sql =
                """
                INSERT INTO invalid_token (id, expire_time)
                VALUES (?, ?)
                ON DUPLICATE KEY UPDATE expire_time = VALUES(expire_time)
                """;
        try (Connection conn = JDBCConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, invalidToken.getId());
            ps.setTimestamp(2, new Timestamp(invalidToken.getExpire_time().getTime()));
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("Lỗi khi lưu token vô hiệu", e);
        }
    }
}
