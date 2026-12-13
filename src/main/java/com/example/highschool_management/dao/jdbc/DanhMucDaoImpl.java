package com.example.highschool_management.dao.jdbc;

import com.example.highschool_management.dao.DanhMucDao;
import com.example.highschool_management.dto.response.CanBoResponse;
import com.example.highschool_management.dto.response.MonHocResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class DanhMucDaoImpl implements DanhMucDao {
    private final JdbcTemplate jdbcTemplate;

    public DanhMucDaoImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String LOP_MON_HOC = """
            FROM mon_hoc
            WHERE LOCATE(LOWER(?), LOWER(ma_nghiep_vu)) > 0
            OR LOCATE(LOWER(?), LOWER(ten)) > 0
            """;
    private static final String LOC_CAN_BO = """
            FROM can_bo
            WHERE LOCATE(LOWER(?), LOWER(ma_nghiep_vu)) > 0
            OR LOCATE(LOWER(?), LOWER(ho_ten)) > 0
            """;

    @Override
    public List<MonHocResponse> layMonHoc(String tuKhoa, int size, long offset){
        String sql = """
                SELECT ma_dinh_danh, ma_nghiep_vu, ten, hinh_thuc_danh_gia, phien_ban
                """ + LOP_MON_HOC + """
                ORDER BY ten, ma_dinh_danh
                LIMIT ? OFFSET ?
                """;
        return jdbcTemplate.query(sql, (rs, soDong) -> new MonHocResponse(
                rs.getInt("ma_dinh_danh"),
                rs.getString("ma_nghiep_vu"),
                rs.getString("ten"),
                rs.getString("hinh_thuc_danh_gia"),
                rs.getInt("phien_ban")
        ), tuKhoa, tuKhoa, size, offset);
    }
    @Override
    public long demMonHoc(String tuKhoa){
        String sql = "SELECT COUNT(*) " + LOP_MON_HOC;
        return jdbcTemplate.queryForObject(sql, Long.class, tuKhoa, tuKhoa);
    }


    @Override
    public List<CanBoResponse> layCanBo(String tuKhoa, int size, long offset) {
        String sql = """
            SELECT ma_dinh_danh, ma_nghiep_vu, ho_ten, phien_ban
            """ + LOC_CAN_BO + """
            ORDER BY ho_ten, ma_dinh_danh
            LIMIT ? OFFSET ?
            """;

        return jdbcTemplate.query(sql, (rs, soDong) -> new CanBoResponse(
                rs.getInt("ma_dinh_danh"),
                rs.getString("ma_nghiep_vu"),
                rs.getString("ho_ten"),
                rs.getInt("phien_ban")
        ), tuKhoa, tuKhoa, size, offset);
    }
    @Override
    public long demCanBo(String tuKhoa) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) " + LOC_CAN_BO,
                Long.class, tuKhoa, tuKhoa
        );
    }
}
