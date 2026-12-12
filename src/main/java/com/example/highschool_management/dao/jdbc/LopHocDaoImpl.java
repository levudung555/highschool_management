package com.example.highschool_management.dao.jdbc;

import com.example.highschool_management.dao.LopHocDao;
import com.example.highschool_management.model.LopHoc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Statement;
import java.util.List;

@Repository
public class LopHocDaoImpl implements LopHocDao {
    private final JdbcTemplate jdbcTemplate;

    public LopHocDaoImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }
    private static final String DIEU_KIEN_LOC = """
            FROM lop_hoc
            WHERE ma_nam_hoc = ?
            AND (? IS NULL OR khoi_lop = ?)
            AND LOCATE(?, ten) > 0
            """;
    @Override
    public List<LopHoc> layTheoNam(
            int maNamHoc, Integer khoi, String tuKhoa, int kichThuoc, long viTriBatDau
    ){
        String sql = """
            SELECT ma_dinh_danh, phien_ban, ma_nam_hoc, ten, khoi_lop
            """ + DIEU_KIEN_LOC + """
            ORDER BY khoi_lop, ten, ma_dinh_danh
            LIMIT ? OFFSET ?
            """;
        return jdbcTemplate.query(sql, (rs, soDong) -> {
            LopHoc lop = new LopHoc();
            lop.setMa_dinh_danh(rs.getInt("ma_dinh_danh"));
            lop.setPhien_ban(rs.getInt("phien_ban"));
            lop.setMa_nam_hoc(rs.getInt("ma_nam_hoc"));
            lop.setTen(rs.getString("ten"));
            lop.setKhoi_lop(rs.getInt("khoi_lop"));
            return lop;
        }, maNamHoc, khoi, khoi, tuKhoa, kichThuoc, viTriBatDau);
    }
    @Override
    public long demTheoNam(int maNamHoc, Integer khoi, String tuKhoa){
        String sql = "SELECT COUNT(*) " + DIEU_KIEN_LOC;
        return jdbcTemplate.queryForObject(sql, Long.class, maNamHoc, khoi, khoi, tuKhoa);
    }
    @Override
    public int them(LopHoc lopHoc){
        String sql = """
                INSERT INTO lop_hoc (ma_nam_hoc, ten, khoi_lop)
                VALUES (?, ?, ?)
                """;
        var khoaTuSinh = new GeneratedKeyHolder();

        jdbcTemplate.update(ketNoi -> {
            var lenh = ketNoi.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            lenh.setInt(1, lopHoc.getMa_nam_hoc());
            lenh.setString(2, lopHoc.getTen());
            lenh.setInt(3, lopHoc.getKhoi_lop());
            return lenh;
        }, khoaTuSinh);

        Number maLop = khoaTuSinh.getKey();
        if (maLop == null) {
            throw new IllegalStateException("Không lấy được mã lớp vừa tạo");
        }

        return Math.toIntExact(maLop.longValue());
    }
}
