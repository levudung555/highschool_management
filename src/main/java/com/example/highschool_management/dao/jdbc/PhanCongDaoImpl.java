package com.example.highschool_management.dao.jdbc;

import com.example.highschool_management.dao.PhanCongDao;
import com.example.highschool_management.dto.response.PhanCongResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class PhanCongDaoImpl implements PhanCongDao {
    private final JdbcTemplate jdbcTemplate;

    @Override
     public Optional<Long> timMaTaiKhoanAdmin(String tenDangNhap){
        String sql = """
                SELECT ma_dinh_danh
                FROM tai_khoan
                WHERE ten_dang_nhap = ?
                AND dang_hoat_dong = 1
                AND vai_tro = 'ADMIN'""";
        return jdbcTemplate.queryForList(sql, Long.class, tenDangNhap).stream().findFirst();
    }

    @Override
    public boolean tonTaiCanBo(long staffId) {
        String sql = """
                SELECT EXISTS(
                    SELECT 1
                    FROM can_bo
                    WHERE ma_dinh_danh = ?
                )""";
        return Boolean.TRUE.equals(jdbcTemplate.queryForObject(sql, Boolean.class, staffId));

    }
    @Override
    public Optional<PhanCongResponse.ChuNhiem> layChuNhiem(long classId, long termId){
        String sql = """
                SELECT pc.ma_can_bo, cb.ho_ten, pc.phien_ban
                FROM phan_cong_chu_nhiem pc
                JOIN can_bo cb ON cb.ma_dinh_danh = pc.ma_can_bo
                WHERE pc.ma_lop=? AND pc.ma_hoc_ky = ?""";
        return jdbcTemplate.query(sql, (rs, soDong) -> new PhanCongResponse.ChuNhiem(
                rs.getLong("ma_can_bo"),
                rs.getString("ho_ten"),
                rs.getInt("phien_ban")
                ), classId, termId
        ).stream().findFirst();
    }
    @Override
    public void themChuNhiem(
            long classId,
            long termId,
            long staffId) {

        String sql = """
            INSERT INTO phan_cong_chu_nhiem(
                ma_lop,
                ma_hoc_ky,
                ma_can_bo
            )
            VALUES (?, ?, ?)
            """;

        jdbcTemplate.update(sql, classId, termId, staffId);
    }
    @Override
    public int suaChuNhiem (long classId, long termId, long staffId, int version){
        String sql = """
                UPDATE phan_cong_chu_nhiem
                SET ma_can_bo = ?, phien_ban = phien_ban +1
                WHERE ma_lop = ? AND ma_hoc_ky = ? AND phien_ban = ?""";
        return jdbcTemplate.update(sql, staffId, classId, termId, version);
    }

    @Override
    public List<PhanCongResponse.MonGiangDay> layDanhSachGiangDay(
            long classId,
            long termId){
        String sql = """
                SELECT ml.ma_dinh_danh AS offering_id,
                ml.phien_ban,
                mh.ma_dinh_danh AS subject_id,
                mh.ten AS subject_name,
                cb.ma_dinh_danh AS staff_id,
                cb.ho_ten AS staff_name
                FROM mon_lop_hoc_ky ml
                JOIN mon_hoc mh ON mh.ma_dinh_danh = ml.ma_mon_hoc
                LEFT JOIN phan_cong_giang_day pc ON pc.ma_mon_lop_hoc_ky = ml.ma_dinh_danh
                LEFT JOIN can_bo cb ON cb.ma_dinh_danh = pc.ma_can_bo
                WHERE ml.ma_lop = ?
                AND ml.ma_hoc_ky = ?
                ORDER BY mh.ten, ml.ma_dinh_danh, cb.ho_ten
                """;
        ResultSetExtractor<List<PhanCongResponse.MonGiangDay>> extractor = rs -> {
            var danhSach = new LinkedHashMap<Long, PhanCongResponse.MonGiangDay>();
            while (rs.next()){
                long offeringId = rs.getLong("offering_id");
                var mon = danhSach.get(offeringId);
                if(mon == null){
                    mon = new PhanCongResponse.MonGiangDay(
                            offeringId,
                            rs.getLong("subject_id"),
                            rs.getString("subject_name"),
                            rs.getInt("phien_ban"),
                            new ArrayList<>()
                    );
                    danhSach.put(offeringId, mon);
                }
                Long staffId = rs.getObject("staff_id", Long.class);
                if(staffId != null){
                    mon.teachers().add(new PhanCongResponse.GiaoVien(
                            staffId,
                            rs.getString("staff_name")
                    ));

                }
            }
            return List.copyOf(danhSach.values());
        };
        return jdbcTemplate.query(sql, extractor, classId, termId);
    }
    @Override
    public Optional<MonLop> khoaMonLop(long offeringId){
        String sql = """
                SELECT ml.ma_lop,
                ml.ma_hoc_ky,
                ml.phien_ban,
                l.ma_nam_hoc AS nam_lop,
                hk.ma_nam_hoc AS nam_ky
                FROM mon_lop_hoc_ky ml
                JOIN lop_hoc l ON l.ma_dinh_danh = ml.ma_lop
                JOIN hoc_ky hk ON hk.ma_dinh_danh = ml.ma_hoc_ky
                WHERE ml.ma_dinh_danh = ?
                FOR UPDATE OF ml""";
        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new MonLop(
                        rs.getLong("ma_lop"),
                        rs.getLong("ma_hoc_ky"),
                        rs.getLong("nam_lop"),
                        rs.getLong("nam_ky"),
                        rs.getInt("phien_ban")
                ),
                offeringId
        ).stream().findFirst();
    }
    @Override
    public List<Long> layMaGiaoVien(long offeringId){
        String sql = """
                SELECT ma_can_bo
                FROM phan_cong_giang_day
                WHERE ma_mon_lop_hoc_ky = ?
                ORDER BY ma_can_bo""";
        return jdbcTemplate.queryForList(sql, Long.class, offeringId);
    }

    @Override
    public void themGiaoVien(long offeringId, long staffId){
        String sql = """
                INSERT INTO phan_cong_giang_day(
                ma_mon_lop_hoc_ky,
                ma_can_bo)
                VALUES (?, ?)""";
        jdbcTemplate.update(sql, offeringId, staffId);
    }
    @Override
    public void goGiaoVien(long offeringId, long staffId){
        String sql = """
                DELETE FROM phan_cong_giang_day
                WHERE ma_mon_lop_hoc_ky = ? AND ma_can_bo = ?""";
        jdbcTemplate.update(sql, offeringId, staffId);
    }
    @Override
    public void tangPhienBanMonLop(long offeringId) {

        String sql = """
            UPDATE mon_lop_hoc_ky
            SET phien_ban = phien_ban + 1
            WHERE ma_dinh_danh = ?
            """;

        jdbcTemplate.update(sql, offeringId);
    }
    @Override
    public void ghiNhatKy(
            long actorId,
            String loaiDoiTuong,
            String khoaDoiTuong,
            String thaoTac,
            String noiDung)
    {
        String sql = """
                INSERT INTO nhat_ky_thay_doi(
                ma_tai_khoan_nguoi_thuc_hien,
                thoi_diem_ghi_utc,
                loai_doi_tuong,
                khoa_dinh_danh_doi_tuong,
                thao_tac,
                noi_dung_thay_doi)
                VALUES (?, UTC_TIMESTAMP(6), ?, ?, ?, ?)""";
        jdbcTemplate.update(sql, actorId, loaiDoiTuong, khoaDoiTuong, thaoTac, noiDung);
    }

}
