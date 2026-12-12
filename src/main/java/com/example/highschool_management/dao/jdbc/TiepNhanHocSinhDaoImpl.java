package com.example.highschool_management.dao.jdbc;

import com.example.highschool_management.dao.TiepNhanHocSinhDao;
import com.example.highschool_management.dto.response.HocSinhChuaPhanLopResponse;
import com.example.highschool_management.dto.response.HocSinhTraCuuResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Statement;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class TiepNhanHocSinhDaoImpl implements TiepNhanHocSinhDao {
    private final JdbcTemplate jdbcTemplate;

    private static final String TIM_HOC_SINH = """
            SELECT ma_dinh_danh, ma_nghiep_vu, ho_ten, ngay_sinh
            FROM hoc_sinh
            WHERE ma_nghiep_vu = ?
            """;
    private static final RowMapper<HocSinhTraCuuResponse> HOC_SINH_MAPPER =
            (rs, rowNum) -> new HocSinhTraCuuResponse(
                    rs.getLong("ma_dinh_danh"),
                    rs.getString("ma_nghiep_vu"),
                    rs.getString("ho_ten"),
                    rs.getObject("ngay_sinh", LocalDate.class)
            );

    @Override
    public Optional<Long> timMaTaiKhoanGiaoVu(String tenDangNhap){
        String sql = """
                SELECT ma_dinh_danh
                FROM tai_khoan
                WHERE ten_dang_nhap = ?
                  AND vai_tro = 'OFFICE'
                  AND dang_hoat_dong = 1
                """;
        return jdbcTemplate.queryForList(sql, Long.class, tenDangNhap).stream().findFirst();
    }
    @Override
    public boolean tonTaiNamHoc(long maNamHoc) {
        String sql = """
            SELECT EXISTS(
                SELECT 1
                FROM nam_hoc
                WHERE ma_dinh_danh = ?
            )
            """;

        return Boolean.TRUE.equals(
                jdbcTemplate.queryForObject(
                        sql, Boolean.class, maNamHoc
                )
        );
    }
    @Override
    public List<HocSinhTraCuuResponse> layDanhSachNguon(
            long maNamHoc, String tuKhoa, int limit, long offset
    ) {
        String sql = """
                SELECT hs.ma_dinh_danh, hs.ma_nghiep_vu, hs.ho_ten, hs.ngay_sinh
                FROM hoc_sinh hs
                WHERE NOT EXISTS (
                    SELECT 1 FROM ho_so_hoc_sinh_theo_nam hsn
                    WHERE hsn.ma_hoc_sinh = hs.ma_dinh_danh AND hsn.ma_nam_hoc = ?
                )
                  AND (LOCATE(LOWER(?), LOWER(hs.ma_nghiep_vu)) > 0
                    OR LOCATE(LOWER(?), LOWER(hs.ho_ten)) > 0)
                ORDER BY hs.ho_ten, hs.ma_dinh_danh
                LIMIT ? OFFSET ?
                """;
        return jdbcTemplate.query(sql, HOC_SINH_MAPPER, maNamHoc, tuKhoa, tuKhoa, limit, offset);
    }

    @Override
    public Optional<HocSinhTraCuuResponse> khoaHocSinhTheoId(long maHocSinh) {
        String sql = """
                SELECT ma_dinh_danh, ma_nghiep_vu, ho_ten, ngay_sinh
                FROM hoc_sinh WHERE ma_dinh_danh = ? FOR UPDATE
                """;
        return jdbcTemplate.query(sql, HOC_SINH_MAPPER, maHocSinh).stream().findFirst();
    }
    @Override
    public HocSinhTraCuuResponse layHoacTaoHocSinh(String maNghiepVu, String hoTen, LocalDate ngaySinh){
        //Nếu mã tồn tại, giữ nguyên họ tên ngày sinh để service đối chiếu
        String sql = """
                INSERT INTO hoc_sinh(ma_nghiep_vu, ho_ten, ngay_sinh)
                VALUES (?, ?, ?)
                ON DUPLICATE KEY UPDATE ma_nghiep_vu = ma_nghiep_vu
                """;
        jdbcTemplate.update(sql, maNghiepVu, hoTen, ngaySinh);
        return jdbcTemplate.queryForObject(
                TIM_HOC_SINH + " FOR UPDATE",
                HOC_SINH_MAPPER,
                maNghiepVu
        );
    }
    @Override
    public Optional<HoSoNam> timHoSoNamDeTiepNhan(long maHocSinh, long maNamHoc){
        String sql = """
                SELECT ma_dinh_danh, nguon_tiep_nhan, tham_chieu_ho_so_nguon, diem_tuyen_sinh
                FROM ho_so_hoc_sinh_theo_nam
                WHERE ma_hoc_sinh = ? AND ma_nam_hoc = ?
                FOR UPDATE
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new HoSoNam(
                rs.getLong("ma_dinh_danh"),
                rs.getString("nguon_tiep_nhan"),
                rs.getString("tham_chieu_ho_so_nguon"),
                rs.getBigDecimal("diem_tuyen_sinh")

        ), maHocSinh, maNamHoc).stream().findFirst();
    }
    @Override
    public long themHoSoNam(long maHocSinh, long maNamHoc, String thamChieuHoSoNguon, BigDecimal diem){
        String sql = """
                INSERT INTO ho_so_hoc_sinh_theo_nam(
                ma_hoc_sinh, ma_nam_hoc, nguon_tiep_nhan, tham_chieu_ho_so_nguon, trang_thai, diem_tuyen_sinh)
                VALUES (?, ?, 'INTAKE', ?, 'ACTIVE', ?)""";
        var keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            var ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, maHocSinh);
            ps.setLong(2, maNamHoc);
            ps.setString(3, thamChieuHoSoNguon);
            ps.setBigDecimal(4, diem);
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("Không thể lấy mã hồ sơ theo năm");
        }
        return key.longValue();
    }
    @Override
    public void ghiNhatKyTiepNhan(
            long maTaiKhoan, long maHoSoTheoNam, long maHocSinh, long maNamHoc
    ) {
        String sql = """
                INSERT INTO nhat_ky_thay_doi (
                    ma_tai_khoan_nguoi_thuc_hien,
                    thoi_diem_ghi_utc,
                    loai_doi_tuong,
                    khoa_dinh_danh_doi_tuong,
                    thao_tac,
                    noi_dung_thay_doi
                )
                VALUES (
                    ?, UTC_TIMESTAMP(6), 'HO_SO_HOC_SINH_THEO_NAM', ?, 'CREATE',
                    JSON_OBJECT(
                        'maHocSinh', ?,
                        'maNamHoc', ?,
                        'nguonTiepNhan', 'INTAKE'
                    )
                )
                """;

        jdbcTemplate.update(
                sql, maTaiKhoan, Long.toString(maHoSoTheoNam), maHocSinh, maNamHoc
        );
    }
    @Override
    public List<HocSinhChuaPhanLopResponse> layDanhSachChuaPhanLop(long maNamHoc){
        String sql = """
                SELECT hsn.ma_dinh_danh AS ma_ho_so_theo_nam,
                       hs.ma_dinh_danh AS ma_hoc_sinh,
                       hs.ma_nghiep_vu,
                       hs.ho_ten,
                       hs.ngay_sinh,
                       hsn.tham_chieu_ho_so_nguon, hsn.diem_tuyen_sinh, hsn.phien_ban
                FROM ho_so_hoc_sinh_theo_nam hsn
                JOIN hoc_sinh hs ON hs.ma_dinh_danh = hsn.ma_hoc_sinh
                WHERE hsn.ma_nam_hoc = ? AND hsn.nguon_tiep_nhan = 'INTAKE' AND hsn.trang_thai = 'ACTIVE'
                AND NOT EXISTS (
                    SELECT 1
                    FROM lich_su_xep_lop ls
                    WHERE ls.ma_ho_so_hoc_sinh_theo_nam = hsn.ma_dinh_danh
                    )
                ORDER BY hsn.diem_tuyen_sinh DESC, hs.ho_ten, hs.ma_dinh_danh
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new HocSinhChuaPhanLopResponse(
                rs.getLong("ma_ho_so_theo_nam"),
                rs.getLong("ma_hoc_sinh"),
                rs.getString("ma_nghiep_vu"),
                rs.getString("ho_ten"),
                rs.getObject("ngay_sinh", LocalDate.class),
                rs.getString("tham_chieu_ho_so_nguon"),
                rs.getBigDecimal("diem_tuyen_sinh"),
                rs.getInt("phien_ban")
        ), maNamHoc);
    }

}
