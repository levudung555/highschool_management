package com.example.highschool_management.dao.jdbc;

import com.example.highschool_management.dao.DangKyMonDao;
import com.example.highschool_management.dto.response.HoSoHocSinhResponse.DangKy;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class DangKyMonDaoImpl implements DangKyMonDao {
    private final JdbcTemplate jdbc;

    @Override
    public Optional<HocKy> timHocKy(long hocSinh, long ky, boolean khoa) {
        String sql = """
                SELECT h.ma_dinh_danh, k.so_thu_tu_hoc_ky, h.trang_thai
                FROM ho_so_hoc_sinh_theo_nam h JOIN hoc_ky k ON k.ma_nam_hoc = h.ma_nam_hoc
                WHERE h.ma_hoc_sinh = ? AND k.ma_dinh_danh = ?
                """;
        return jdbc.query(sql + (khoa ? " FOR UPDATE" : ""),
                (rs, i) -> new HocKy(rs.getLong(1), rs.getInt(2), rs.getString(3)), hocSinh, ky)
                .stream().findFirst();
    }

    @Override
    public List<DangKy> danhSach(long hoSo, long ky) {
        return jdbc.query("""
                SELECT d.ma_mon_hoc, m.ten, d.trang_thai, d.can_cu, d.phien_ban, d.can_doi_chieu
                FROM dang_ky_hoc_mon d JOIN mon_hoc m ON m.ma_dinh_danh = d.ma_mon_hoc
                WHERE d.ma_ho_so_hoc_sinh_theo_nam = ? AND d.ma_hoc_ky = ?
                ORDER BY m.ten, d.ma_mon_hoc
                """, (rs, i) -> new DangKy(rs.getLong(1), rs.getString(2), rs.getString(3),
                rs.getString(4), rs.getInt(5), rs.getBoolean(6)), hoSo, ky);
    }

    @Override
    public Set<Long> monDuocHoc(long hoSo, long ky) {
        return new HashSet<>(jdbc.queryForList("""
                SELECT DISTINCT m.ma_mon_hoc FROM lich_su_xep_lop x
                JOIN mon_lop_hoc_ky m ON m.ma_lop = x.ma_lop
                JOIN hoc_ky k ON k.ma_dinh_danh = m.ma_hoc_ky
                WHERE x.ma_ho_so_hoc_sinh_theo_nam = ? AND m.ma_hoc_ky = ?
                  AND x.ngay_bat_dau <= k.ngay_ket_thuc
                  AND (x.ngay_ket_thuc IS NULL OR x.ngay_ket_thuc > k.ngay_bat_dau)
                """, Long.class, hoSo, ky));
    }

    @Override
    public void them(long hoSo, long ky, long mon, String trangThai, String canCu) {
        jdbc.update("""
                INSERT INTO dang_ky_hoc_mon(ma_ho_so_hoc_sinh_theo_nam, ma_hoc_ky, ma_mon_hoc, trang_thai, can_cu)
                VALUES (?, ?, ?, ?, ?)
                """, hoSo, ky, mon, trangThai, canCu);
    }

    @Override
    public int sua(long hoSo, long ky, long mon, String trangThai, String canCu, int version) {
        return jdbc.update("""
                UPDATE dang_ky_hoc_mon SET trang_thai = ?, can_cu = ?, can_doi_chieu = FALSE,
                    phien_ban = phien_ban + 1
                WHERE ma_ho_so_hoc_sinh_theo_nam = ? AND ma_hoc_ky = ? AND ma_mon_hoc = ? AND phien_ban = ?
                """, trangThai, canCu, hoSo, ky, mon, version);
    }

    @Override
    public void yeuCauDoiChieu(long hoSo, long ky, long mon) {
        // Chỉ bật cờ với đăng ký đã có, giữ nguyên miễn giảm và căn cứ.
        jdbc.update("""
                INSERT INTO dang_ky_hoc_mon(ma_ho_so_hoc_sinh_theo_nam, ma_hoc_ky, ma_mon_hoc, trang_thai, can_doi_chieu)
                VALUES (?, ?, ?, 'ACTIVE', TRUE)
                ON DUPLICATE KEY UPDATE can_doi_chieu = TRUE, phien_ban = phien_ban + 1
                """, hoSo, ky, mon);
    }

    @Override
    public int kyDauTienBiAnhHuong(int nam, LocalDate ngay) {
        return jdbc.queryForObject("""
                SELECT COALESCE(MIN(so_thu_tu_hoc_ky), 1) FROM hoc_ky
                WHERE ma_nam_hoc = ? AND ngay_ket_thuc >= ?
                """, Integer.class, nam, ngay);
    }
}
