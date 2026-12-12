package com.example.highschool_management.dao.jdbc;

import com.example.highschool_management.dao.CauHinhMonLopDao;
import com.example.highschool_management.dto.response.CauHinhMonLopResponse;
import com.example.highschool_management.dto.response.CotMauResponse;
import com.example.highschool_management.exception.LoiNamHoc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;

@Repository
public class CauHinhMonLopDaoImpl implements CauHinhMonLopDao {
    private final JdbcTemplate jdbcTemplate;

    public CauHinhMonLopDaoImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<Long> timNamCuaKy(long kyId, boolean khoa){
        String sql = """
                SELECT ma_nam_hoc
                FROM hoc_ky
                WHERE ma_dinh_danh = ?""";
        if(khoa){
            sql += " FOR UPDATE";
        }
        return jdbcTemplate.queryForList(sql, Long.class, kyId).stream().findFirst();
    }
    @Override
    public Optional<Lop> timLop(long lopId, boolean khoa){
        String sql = """
                SELECT ma_nam_hoc, phien_ban
                FROM lop_hoc
                WHERE ma_dinh_danh = ?""";
        if(khoa){
            sql += " FOR UPDATE";
        }
        return jdbcTemplate.query(sql, (rs, soDong) -> new Lop(
                rs.getLong("ma_nam_hoc"),
                rs.getInt("phien_ban")
        ), lopId).stream().findFirst();
    }
    @Override
    public boolean tonTaiMon(long monId){
        String sql = """
                SELECT EXISTS(
                    SELECT 1
                    FROM mon_hoc
                    WHERE ma_dinh_danh = ?
                )""";
        return jdbcTemplate.queryForObject(sql, Boolean.class, monId);
    }
    @Override
    public List<CotMauResponse> layMauCot(long kyId, long monId){
        String sql = """
                SELECT ma_dinh_danh, ma_nghiep_vu, loai
                FROM cot_diem
                WHERE ma_hoc_ky = ? AND ma_mon_hoc = ?
                ORDER BY ma_dinh_danh
                """;
        return jdbcTemplate.query(sql, (rs, soDong) -> new CotMauResponse(
                rs.getLong("ma_dinh_danh"),
                rs.getString("ma_nghiep_vu"),
                rs.getString("loai")
        ), kyId, monId);

    }
    @Override
    public CotMauResponse layHoacTaoCot(long kyId, long monId, String code, String kind){
        String sql = """
                SELECT ma_dinh_danh, ma_nghiep_vu, loai
                FROM cot_diem
                WHERE ma_hoc_ky = ?
                AND ma_mon_hoc = ?
                AND ma_nghiep_vu = ?""";
        var cotCu = jdbcTemplate.query(sql, (rs, soDong) -> new CotMauResponse(
                rs.getLong("ma_dinh_danh"),
                rs.getString("ma_nghiep_vu"),
                rs.getString("loai")
        ), kyId, monId, code);
        if(!cotCu.isEmpty()){
            return cotCu.get(0);
        }

        long id = themLayId("""
            INSERT INTO cot_diem (
                ma_hoc_ky, ma_mon_hoc, ma_nghiep_vu, loai
            )
            VALUES (?, ?, ?, ?)
            """, kyId, monId, code, kind);
        return new CotMauResponse(id, code, kind);
    }

    private long themLayId(String sql, Object... thamSo) {
        var khoa = new GeneratedKeyHolder();

        jdbcTemplate.update(ketNoi -> {
            var lenh = ketNoi.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS
            );

            for (int i = 0; i < thamSo.length; i++) {
                lenh.setObject(i + 1, thamSo[i]);
            }

            return lenh;
        }, khoa);

        Number id = khoa.getKey();
        if (id == null) {
            throw new IllegalStateException("MySQL không trả về mã vừa tạo");
        }

        return id.longValue();
    }
    @Override
    public List<LopDangHoc> layLopDangHoc(long kyId, long monId){
        String sql = """
                SELECT ma_lop, ma_dinh_danh
                FROM mon_lop_hoc_ky
                WHERE ma_hoc_ky = ? AND ma_mon_hoc = ?""";
        return jdbcTemplate.query(sql, (rs, soDong) -> new LopDangHoc(
                rs.getLong("ma_lop"),
                rs.getLong("ma_dinh_danh")
        ), kyId, monId);

    }
    @Override
    public long themMonVaoLop(long lopId, long kyId, long monId){
        String sql = """
                INSERT INTO mon_lop_hoc_ky (ma_lop, ma_hoc_ky, ma_mon_hoc)
                VALUES (?, ?, ?)
                """;
        return themLayId(sql, lopId, kyId, monId);
    }
    @Override
    public int boSungCotConThieu(long offeringId){
        String sql = """
                INSERT INTO cot_diem_ap_dung_cho_lop(
                ma_mon_lop_hoc_ky, ma_cot_diem
                )
                SELECT mlhk.ma_dinh_danh, cd.ma_dinh_danh
                FROM mon_lop_hoc_ky mlhk
                JOIN cot_diem cd ON cd.ma_hoc_ky = mlhk.ma_hoc_ky
                AND cd.ma_mon_hoc = mlhk.ma_mon_hoc
                LEFT JOIN cot_diem_ap_dung_cho_lop ad
                ON ad.ma_mon_lop_hoc_ky = mlhk.ma_dinh_danh
                AND ad.ma_cot_diem = cd.ma_dinh_danh
                WHERE mlhk.ma_dinh_danh = ?
                AND ad.ma_dinh_danh IS NULL
                """;
        return jdbcTemplate.update(sql, offeringId);
    }
    @Override
    public List<CauHinhMonLopResponse.Mon> docCauHinh(long lopId, long kyId){
        String sql = """
                SELECT ml.ma_dinh_danh AS offering_id,
                 mh.ma_dinh_danh AS subject_id,
                 mh.ten AS subject_name,
                 ad.ma_dinh_danh AS template_slot_id,
                 cd.ma_dinh_danh AS slot_id,
                 cd.ma_nghiep_vu AS slot_code,
                 cd.loai AS slot_kind
                FROM mon_lop_hoc_ky ml
                JOIN mon_hoc mh ON mh.ma_dinh_danh = ml.ma_mon_hoc
                LEFT JOIN cot_diem_ap_dung_cho_lop ad ON ad.ma_mon_lop_hoc_ky = ml.ma_dinh_danh
                LEFT JOIN cot_diem cd ON cd.ma_dinh_danh = ad.ma_cot_diem
                WHERE ml.ma_lop = ? AND ml.ma_hoc_ky = ?
                ORDER BY mh.ten, ml.ma_dinh_danh, cd.ma_dinh_danh
                """;
        ResultSetExtractor<List<CauHinhMonLopResponse.Mon>> doc = rs -> {
            var cacMon = new LinkedHashMap<Long, CauHinhMonLopResponse.Mon>();
            while (rs.next()) {
                Long offeringId = rs.getLong("offering_id");
                var mon = cacMon.get(offeringId);
                if(mon == null) {
                    mon = new CauHinhMonLopResponse.Mon(
                            offeringId,
                            rs.getLong("subject_id"),
                            rs.getString("subject_name"),
                            new ArrayList<>()
                    );
                    cacMon.put(offeringId, mon);
                }
                Long templateId = rs.getObject("template_slot_id", Long.class);
                if(templateId != null) {
                    mon.slots().add(new CauHinhMonLopResponse.Cot(
                            templateId,
                            rs.getLong("slot_id"),
                            rs.getString("slot_code"),
                            rs.getString("slot_kind")
                    ));
                }
            }
            return List.copyOf(cacMon.values());
        };
        return jdbcTemplate.query(sql, doc, lopId, kyId);
    }
    @Override
    public void goMonKhoiLop(long offeringId) {
        jdbcTemplate.queryForObject("""
            SELECT ma_dinh_danh
            FROM mon_lop_hoc_ky
            WHERE ma_dinh_danh = ?
            FOR UPDATE
            """, Long.class, offeringId);
        boolean coDiem = Boolean.TRUE.equals(jdbcTemplate.queryForObject("""
            SELECT EXISTS(
                SELECT 1 FROM diem_hoc_sinh
                WHERE ma_mon_lop_hoc_ky = ?
            )
            """, Boolean.class, offeringId));

        if (coDiem) {
            throw new LoiNamHoc(409, "OFFERING_HAS_MARKS", "items",
                    "Môn của lớp đã có điểm nên không thể gỡ");
        }

        try {
            jdbcTemplate.update("""
                DELETE FROM cot_diem_ap_dung_cho_lop
                WHERE ma_mon_lop_hoc_ky = ?
                """, offeringId);

            jdbcTemplate.update("""
                DELETE FROM mon_lop_hoc_ky
                WHERE ma_dinh_danh = ?
                """, offeringId);
        } catch (DataIntegrityViolationException ex) {
            throw new LoiNamHoc(409, "OFFERING_IN_USE", "items",
                    "Môn của lớp đang có phân công, khóa cột hoặc dữ liệu liên quan");
        }

    }
    @Override
    public void tangPhienBanLop(long lopId) {
        jdbcTemplate.update("""
            UPDATE lop_hoc
            SET phien_ban = phien_ban + 1
            WHERE ma_dinh_danh = ?
            """, lopId);
    }

}
