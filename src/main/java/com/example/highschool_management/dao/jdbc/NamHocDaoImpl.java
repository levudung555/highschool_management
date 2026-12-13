package com.example.highschool_management.dao.jdbc;

import com.example.highschool_management.dao.NamHocDao;
import com.example.highschool_management.model.NamHoc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

@Repository
public class NamHocDaoImpl implements NamHocDao {
    private final JdbcTemplate jdbcTemplate;
    public  NamHocDaoImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<NamHoc> layDanhSach(int kichThuocTrang, long viTriBatDau){
        String sql = """
                SELECT ma_dinh_danh,
                phien_ban,
                ma_nghiep_vu,
                ngay_bat_dau,
                ngay_ket_thuc
                FROM nam_hoc
                ORDER BY ngay_bat_dau DESC, ma_dinh_danh DESC
                LIMIT ? OFFSET ?
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            NamHoc namHoc = new NamHoc();
            namHoc.setMa_dinh_danh(rs.getInt("ma_dinh_danh"));
            namHoc.setPhien_ban(rs.getInt("phien_ban"));
            namHoc.setMa_nghiep_vu(rs.getString("ma_nghiep_vu"));
            namHoc.setNgay_bat_dau(rs.getObject("ngay_bat_dau", LocalDate.class));
            namHoc.setNgay_ket_thuc(rs.getObject("ngay_ket_thuc", LocalDate.class));
            return namHoc;
        }, kichThuocTrang, viTriBatDau);
    }
    @Override
    public long demTatCa() {
        String sql = "SELECT COUNT(*) FROM nam_hoc";
        return jdbcTemplate.queryForObject(sql, Long.class);
    }
    @Override
    public int them(NamHoc namHoc) {
        String sql = """
                INSERT INTO nam_hoc (ma_nghiep_vu, ngay_bat_dau, ngay_ket_thuc)
                VALUES (?, ?, ?)
                """;
        var keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, namHoc.getMa_nghiep_vu());
            ps.setDate(2, java.sql.Date.valueOf(namHoc.getNgay_bat_dau()));
            ps.setDate(3, java.sql.Date.valueOf(namHoc.getNgay_ket_thuc()));
            return ps;
        }, keyHolder);

        Number maDinhDanh = keyHolder.getKey();
        if (maDinhDanh == null) {
            throw new IllegalStateException("Không thể lấy mã định danh sau khi thêm năm học");
        }
        return maDinhDanh.intValue();
    }
}
