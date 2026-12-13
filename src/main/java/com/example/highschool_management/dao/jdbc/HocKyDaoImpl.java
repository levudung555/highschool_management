package com.example.highschool_management.dao.jdbc;


import com.example.highschool_management.dao.HocKyDao;
import com.example.highschool_management.model.HocKy;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class HocKyDaoImpl implements HocKyDao {

    private JdbcTemplate jdbcTemplate;

    public HocKyDaoImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }
    @Override
    public Optional<KhoangNgayNamHoc> timKhoangNgayNamHoc(int maNamHoc, boolean khoaDeGhi){
        String sql = """
                SELECT ngay_bat_dau, ngay_ket_thuc
                FROM nam_hoc
                WHERE ma_dinh_danh = ?
                """;
        if(khoaDeGhi){
            sql += " FOR UPDATE";
        }
        return jdbcTemplate.query(sql, (rs, rowNum) -> new KhoangNgayNamHoc(
                rs.getObject("ngay_bat_dau", java.time.LocalDate.class),
                rs.getObject("ngay_ket_thuc", java.time.LocalDate.class)
        ), maNamHoc).stream().findFirst();
    }
    @Override
    public List<HocKy> layTheoNam(int maNamHoc){
        String sql = """
                SELECT ma_dinh_danh, phien_ban, ma_nam_hoc, so_thu_tu_hoc_ky, ngay_bat_dau, ngay_ket_thuc
                FROM hoc_ky
                WHERE ma_nam_hoc = ?
                ORDER BY so_thu_tu_hoc_ky
                """;
        return jdbcTemplate.query(sql, (rs, soDong) -> {
            HocKy hocKy = new HocKy();
            hocKy.setMa_dinh_danh(rs.getInt("ma_dinh_danh"));
            hocKy.setPhien_ban(rs.getInt("phien_ban"));
            hocKy.setMa_nam_hoc(rs.getInt("ma_nam_hoc"));
            hocKy.setSo_thu_tu_hoc_ky(rs.getInt("so_thu_tu_hoc_ky"));
            hocKy.setNgay_bat_dau(rs.getObject("ngay_bat_dau", LocalDate.class));
            hocKy.setNgay_ket_thuc(rs.getObject("ngay_ket_thuc", LocalDate.class));
            return hocKy;
        }, maNamHoc);
    }
    @Override
    public int them(HocKy hocKy) {
        String sql = """
            INSERT INTO hoc_ky (
                ma_nam_hoc, so_thu_tu_hoc_ky, ngay_bat_dau, ngay_ket_thuc
            )
            VALUES (?, ?, ?, ?)
            """;

        var khoaTuSinh = new GeneratedKeyHolder();

        jdbcTemplate.update(ketNoi -> {
            var lenh = ketNoi.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            lenh.setInt(1, hocKy.getMa_nam_hoc());
            lenh.setInt(2, hocKy.getSo_thu_tu_hoc_ky());
            lenh.setDate(3, Date.valueOf(hocKy.getNgay_bat_dau()));
            lenh.setDate(4, Date.valueOf(hocKy.getNgay_ket_thuc()));
            return lenh;
        }, khoaTuSinh);

        Number maHocKy = khoaTuSinh.getKey();
        if (maHocKy == null) {
            throw new IllegalStateException("Không lấy được mã học kỳ vừa tạo");
        }
        return Math.toIntExact(maHocKy.longValue());
    }
}


