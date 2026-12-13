package com.example.highschool_management.dao.jdbc;

import com.example.highschool_management.dao.PhanLopDao;
import com.example.highschool_management.dto.response.PhanLopResponse.ThanhVien;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
public class PhanLopDaoImpl implements PhanLopDao {
    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate named;

    public PhanLopDaoImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.named = new NamedParameterJdbcTemplate(jdbc);
    }

    @Override
    public Optional<Long> giaoVu(String tenDangNhap, boolean khoa) {
        String sql = """
                SELECT ma_dinh_danh FROM tai_khoan
                WHERE ten_dang_nhap = ? AND vai_tro = 'OFFICE' AND dang_hoat_dong = 1
                """;
        return jdbc.queryForList(sql + (khoa ? " FOR UPDATE" : ""), Long.class, tenDangNhap)
                .stream().findFirst();
    }

    @Override
    public Map<Long, HoSo> hoSo(List<Long> ids, boolean khoa) {
        String sql = """
                SELECT h.ma_dinh_danh, h.ma_nam_hoc, hs.ma_nghiep_vu, hs.ho_ten,
                       h.diem_tuyen_sinh, h.phien_ban,
                       (h.nguon_tiep_nhan = 'INTAKE' AND h.trang_thai = 'ACTIVE') AS hop_le,
                       EXISTS (SELECT 1 FROM lich_su_xep_lop ls
                               WHERE ls.ma_ho_so_hoc_sinh_theo_nam = h.ma_dinh_danh) AS da_xep
                FROM ho_so_hoc_sinh_theo_nam h JOIN hoc_sinh hs ON hs.ma_dinh_danh = h.ma_hoc_sinh
                WHERE h.ma_dinh_danh IN (:ids) ORDER BY h.ma_dinh_danh
                """;
        var rows = named.query(sql + (khoa ? " FOR UPDATE" : ""), Map.of("ids", ids),
                (rs, i) -> new HoSo(rs.getLong("ma_dinh_danh"), rs.getLong("ma_nam_hoc"),
                        rs.getString("ma_nghiep_vu"), rs.getString("ho_ten"),
                        rs.getBigDecimal("diem_tuyen_sinh"), rs.getInt("phien_ban"),
                        rs.getBoolean("hop_le"), rs.getBoolean("da_xep")));
        return rows.stream().collect(Collectors.toMap(HoSo::id, Function.identity()));
    }

    @Override
    public Map<Long, Lop> lop(List<Long> ids, boolean khoa) {
        String sql = """
                SELECT ma_dinh_danh, ma_nam_hoc, ten, khoi_lop, si_so_toi_da FROM lop_hoc
                WHERE ma_dinh_danh IN (:ids) ORDER BY ma_dinh_danh
                """;
        var rows = named.query(sql + (khoa ? " FOR UPDATE" : ""), Map.of("ids", ids),
                (rs, i) -> new Lop(rs.getLong("ma_dinh_danh"), rs.getLong("ma_nam_hoc"),
                        rs.getString("ten"), rs.getInt("khoi_lop"), rs.getInt("si_so_toi_da")));
        return rows.stream().collect(Collectors.toMap(Lop::id, Function.identity()));
    }

    @Override
    public Map<Long, Integer> siSoCaoNhat(List<Long> ids, LocalDate tuNgay, LocalDate cuoiNam) {
        // Tính cả học sinh sẽ vào lớp sau ngày xác nhận. Ngày kết thúc đã thuộc lớp khác.
        String sql = """
                SELECT ma_lop, ngay_bat_dau, ngay_ket_thuc FROM lich_su_xep_lop
                WHERE ma_lop IN (:ids) AND ngay_bat_dau <= :cuoiNam
                  AND (ngay_ket_thuc IS NULL OR ngay_ket_thuc > :tuNgay)
                """;
        Map<Long, TreeMap<LocalDate, Integer>> bienDong = new HashMap<>();
        named.query(sql, Map.of("ids", ids, "cuoiNam", cuoiNam, "tuNgay", tuNgay), rs -> {
            var moc = bienDong.computeIfAbsent(rs.getLong("ma_lop"), id -> new TreeMap<>());
            var vao = rs.getObject("ngay_bat_dau", LocalDate.class);
            var ra = rs.getObject("ngay_ket_thuc", LocalDate.class);
            moc.merge(vao.isBefore(tuNgay) ? tuNgay : vao, 1, Integer::sum);
            if (ra != null) {
                moc.merge(ra, -1, Integer::sum);
            }
        });
        Map<Long, Integer> ketQua = new HashMap<>();
        bienDong.forEach((lop, moc) -> {
            int siSo = 0;
            for (int thayDoi : moc.values()) {
                siSo += thayDoi;
                ketQua.merge(lop, siSo, Math::max);
            }
        });
        return ketQua;
    }

    @Override
    public List<Mon> monHoc(List<Long> ids, LocalDate tuNgay) {
        String sql = """
                SELECT m.ma_lop, m.ma_hoc_ky, m.ma_mon_hoc
                FROM mon_lop_hoc_ky m JOIN hoc_ky k ON k.ma_dinh_danh = m.ma_hoc_ky
                JOIN lop_hoc l ON l.ma_dinh_danh = m.ma_lop AND l.ma_nam_hoc = k.ma_nam_hoc
                WHERE m.ma_lop IN (:ids) AND k.ngay_ket_thuc >= :ngay
                ORDER BY m.ma_lop, m.ma_hoc_ky, m.ma_mon_hoc
                """;
        return named.query(sql, Map.of("ids", ids, "ngay", tuNgay),
                (rs, i) -> new Mon(rs.getLong(1), rs.getLong(2), rs.getLong(3)));
    }

    @Override
    public void capNhatDiem(long hoSo, BigDecimal diem) {
        jdbc.update("""
                UPDATE ho_so_hoc_sinh_theo_nam SET diem_tuyen_sinh = ?, phien_ban = phien_ban + 1
                WHERE ma_dinh_danh = ?
                """, diem, hoSo);
    }

    @Override
    public long xepLop(long hoSo, long lop, LocalDate ngay, String lyDo) {
        var keys = new GeneratedKeyHolder();
        String sql = """
                INSERT INTO lich_su_xep_lop(ma_ho_so_hoc_sinh_theo_nam, ma_lop, ngay_bat_dau, ly_do)
                VALUES (?, ?, ?, ?)
                """;
        jdbc.update(c -> {
            var ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, hoSo);
            ps.setLong(2, lop);
            ps.setObject(3, ngay);
            ps.setString(4, lyDo);
            return ps;
        }, keys);
        return Objects.requireNonNull(keys.getKey()).longValue();
    }

    @Override
    public void dangKyMon(long hoSo, List<Mon> danhSach) {
        if (danhSach.isEmpty()) {
            return;
        }
        // Giữ nguyên đăng ký cá nhân (kể cả MG/KH) nếu đã có.
        String sql = """
                INSERT INTO dang_ky_hoc_mon(ma_ho_so_hoc_sinh_theo_nam, ma_hoc_ky, ma_mon_hoc, trang_thai)
                VALUES (?, ?, ?, 'ACTIVE') ON DUPLICATE KEY UPDATE trang_thai = trang_thai
                """;
        jdbc.batchUpdate(sql, danhSach, 100, (ps, mon) -> {
            ps.setLong(1, hoSo);
            ps.setLong(2, mon.ky());
            ps.setLong(3, mon.mon());
        });
    }

    @Override
    public void ghiNhatKy(long actor, String loai, long id, String thaoTac, String json) {
        jdbc.update("""
                INSERT INTO nhat_ky_thay_doi(ma_tai_khoan_nguoi_thuc_hien, thoi_diem_ghi_utc,
                    loai_doi_tuong, khoa_dinh_danh_doi_tuong, thao_tac, noi_dung_thay_doi)
                VALUES (?, UTC_TIMESTAMP(6), ?, ?, ?, ?)
                """, actor, loai, Long.toString(id), thaoTac, json);
    }

    @Override
    public Optional<YeuCauCu> ketQuaCu(long actor, String route, String key) {
        return jdbc.query("""
                SELECT ma_bam_noi_dung_yeu_cau, noi_dung_phan_hoi FROM nhat_ky_yeu_cau
                WHERE ma_tai_khoan_nguoi_thuc_hien = ? AND duong_dan_xu_ly = ?
                  AND khoa_chong_lap_yeu_cau = ?
                """, (rs, i) -> new YeuCauCu(rs.getString(1), rs.getString(2)), actor, route, key)
                .stream().findFirst();
    }

    @Override
    public void luuKetQua(long actor, String route, String key, String maBam, String json) {
        jdbc.update("""
                INSERT INTO nhat_ky_yeu_cau(ma_tai_khoan_nguoi_thuc_hien, duong_dan_xu_ly,
                        khoa_chong_lap_yeu_cau, ma_bam_noi_dung_yeu_cau, noi_dung_phan_hoi)
                VALUES (?, ?, ?, ?, ?)
                """, actor, route, key, maBam, json);
    }

    @Override
    public List<ThanhVien> danhSachLop(long lop, LocalDate ngay) {
        return jdbc.query("""
                SELECT ls.ma_dinh_danh, h.ma_dinh_danh, hs.ma_nghiep_vu, hs.ho_ten, hs.ngay_sinh,
                       h.nguon_tiep_nhan, h.tham_chieu_ho_so_nguon, ls.ngay_bat_dau, ls.ngay_ket_thuc
                FROM lich_su_xep_lop ls
                JOIN ho_so_hoc_sinh_theo_nam h ON h.ma_dinh_danh = ls.ma_ho_so_hoc_sinh_theo_nam
                JOIN hoc_sinh hs ON hs.ma_dinh_danh = h.ma_hoc_sinh
                WHERE ls.ma_lop = ? AND ls.ngay_bat_dau <= ?
                  AND (ls.ngay_ket_thuc IS NULL OR ls.ngay_ket_thuc > ?)
                ORDER BY hs.ho_ten, hs.ma_dinh_danh
                """, (rs, i) -> new ThanhVien(rs.getLong(1), rs.getLong(2), rs.getString(3),
                rs.getString(4), rs.getObject(5, LocalDate.class), rs.getString(6), rs.getString(7),
                rs.getObject(8, LocalDate.class), rs.getObject(9, LocalDate.class)), lop, ngay, ngay);
    }
}
