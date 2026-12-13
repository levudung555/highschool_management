package com.example.highschool_management.dao.jdbc;

import com.example.highschool_management.dao.HoSoHocSinhDao;
import com.example.highschool_management.dto.response.HoSoHocSinhResponse.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

@Repository
public class HoSoHocSinhDaoImpl implements HoSoHocSinhDao {
    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate named;

    public HoSoHocSinhDaoImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.named = new NamedParameterJdbcTemplate(jdbc);
    }

    // Một dòng cho mỗi hồ sơ năm. Khi chưa chọn ngày, lấy khoảng lớp mới nhất của năm.
    private static final String TIM_KIEM = """
            FROM hoc_sinh s
            LEFT JOIN ho_so_hoc_sinh_theo_nam h ON h.ma_hoc_sinh = s.ma_dinh_danh
            LEFT JOIN nam_hoc n ON n.ma_dinh_danh = h.ma_nam_hoc
            LEFT JOIN lich_su_xep_lop x ON x.ma_dinh_danh = (
                SELECT m.ma_dinh_danh FROM lich_su_xep_lop m
                WHERE m.ma_ho_so_hoc_sinh_theo_nam = h.ma_dinh_danh
                  AND (:ngay IS NULL OR (m.ngay_bat_dau <= :ngay
                       AND (m.ngay_ket_thuc IS NULL OR m.ngay_ket_thuc > :ngay)))
                ORDER BY m.ngay_bat_dau DESC LIMIT 1
            )
            LEFT JOIN lop_hoc l ON l.ma_dinh_danh = x.ma_lop
            WHERE (:nam IS NULL OR h.ma_nam_hoc = :nam)
              AND (:ngay IS NULL OR :ngay BETWEEN n.ngay_bat_dau AND n.ngay_ket_thuc)
              AND (:khoi IS NULL OR l.khoi_lop = :khoi)
              AND (:lop IS NULL OR x.ma_lop = :lop)
              AND (LOCATE(LOWER(:q), LOWER(s.ma_nghiep_vu)) > 0 OR LOCATE(LOWER(:q), LOWER(s.ho_ten)) > 0)
            """;

    private Map<String, Object> thamSo(BoLoc loc) {
        Map<String, Object> params = new HashMap<>();
        params.put("q", loc.q().strip());
        params.put("nam", loc.yearId());
        params.put("khoi", loc.grade());
        params.put("lop", loc.classId());
        params.put("ngay", loc.asOf());
        return params;
    }

    @Override
    public List<KetQuaTim> tim(BoLoc loc, int limit, long offset) {
        var params = thamSo(loc);
        params.put("size", limit);
        params.put("offset", offset);
        String sql = """
                SELECT s.ma_dinh_danh, s.ma_nghiep_vu, s.ho_ten, s.ngay_sinh,
                       h.ma_dinh_danh, h.ma_nam_hoc, x.ma_lop, l.ten, l.khoi_lop
                """ + TIM_KIEM + """
                ORDER BY s.ho_ten, s.ma_dinh_danh, n.ngay_bat_dau DESC
                LIMIT :size OFFSET :offset
                """;
        return named.query(sql, params, (rs, i) -> new KetQuaTim(
                rs.getLong(1), rs.getString(2), rs.getString(3), rs.getObject(4, LocalDate.class),
                rs.getObject(5, Long.class), rs.getObject(6, Long.class), rs.getObject(7, Long.class),
                rs.getString(8), rs.getObject(9, Integer.class)));
    }

    @Override
    public long dem(BoLoc loc) {
        return named.queryForObject("SELECT COUNT(*) " + TIM_KIEM, thamSo(loc), Long.class);
    }

    @Override
    public Optional<HocSinh> hocSinh(long id, boolean khoa) {
        String sql = """
                SELECT ma_nghiep_vu, ho_ten, ngay_sinh, thong_tin_lien_he, phien_ban
                FROM hoc_sinh WHERE ma_dinh_danh = ?
                """;
        return jdbc.query(sql + (khoa ? " FOR UPDATE" : ""), (rs, i) -> new HocSinh(
                id, rs.getString("ma_nghiep_vu"), rs.getString("ho_ten"),
                rs.getObject("ngay_sinh", LocalDate.class), rs.getString("thong_tin_lien_he"),
                rs.getInt("phien_ban")), id).stream().findFirst();
    }

    private static final String COT_LICH_SU = """
            x.ma_dinh_danh AS id_lan_hoc, x.ma_lop, l.ten, l.khoi_lop,
            x.ngay_bat_dau, x.ngay_ket_thuc, x.ly_do, x.phien_ban
            """;

    private QuaTrinh docLichSu(ResultSet rs) throws SQLException {
        return new QuaTrinh(rs.getLong("id_lan_hoc"), rs.getLong("ma_lop"), rs.getString("ten"),
                rs.getInt("khoi_lop"), rs.getObject("ngay_bat_dau", LocalDate.class),
                rs.getObject("ngay_ket_thuc", LocalDate.class), rs.getString("ly_do"), rs.getInt("phien_ban"));
    }

    @Override
    public List<NamHoc> quaTrinh(long id, Long yearId) {
        String sql = """
                SELECT h.ma_dinh_danh AS ho_so, h.ma_nam_hoc, n.ma_nghiep_vu, h.trang_thai,
                       h.nguon_tiep_nhan, h.tham_chieu_ho_so_nguon,
                """ + COT_LICH_SU + """
                FROM ho_so_hoc_sinh_theo_nam h JOIN nam_hoc n ON n.ma_dinh_danh = h.ma_nam_hoc
                LEFT JOIN lich_su_xep_lop x ON x.ma_ho_so_hoc_sinh_theo_nam = h.ma_dinh_danh
                LEFT JOIN lop_hoc l ON l.ma_dinh_danh = x.ma_lop
                WHERE h.ma_hoc_sinh = ? AND (? IS NULL OR h.ma_nam_hoc = ?)
                ORDER BY n.ngay_bat_dau DESC, h.ma_dinh_danh, x.ngay_bat_dau
                """;
        Map<Long, NamHoc> nam = new LinkedHashMap<>();
        jdbc.query(sql, rs -> {
            long hoSo = rs.getLong("ho_so");
            if (!nam.containsKey(hoSo)) {
                nam.put(hoSo, new NamHoc(hoSo, rs.getLong("ma_nam_hoc"), rs.getString("ma_nghiep_vu"),
                        rs.getString("trang_thai"), rs.getString("nguon_tiep_nhan"),
                        rs.getString("tham_chieu_ho_so_nguon"), new ArrayList<>()));
            }
            if (rs.getObject("id_lan_hoc") != null) {
                nam.get(hoSo).memberships().add(docLichSu(rs));
            }
        }, id, yearId, yearId);
        return List.copyOf(nam.values());
    }

    @Override
    public int sua(HocSinh hs, int phienBanCu) {
        return jdbc.update("""
                UPDATE hoc_sinh SET ho_ten = ?, ngay_sinh = ?, thong_tin_lien_he = ?, phien_ban = phien_ban + 1
                WHERE ma_dinh_danh = ? AND phien_ban = ?
                """, hs.name(), hs.birth(), hs.contact(), hs.studentId(), phienBanCu);
    }

    @Override
    public Optional<HoSoNam> hoSoNam(long id, boolean khoa) {
        String sql = """
                SELECT ma_hoc_sinh, ma_nam_hoc, trang_thai
                FROM ho_so_hoc_sinh_theo_nam WHERE ma_dinh_danh = ?
                """;
        return jdbc.query(sql + (khoa ? " FOR UPDATE" : ""), (rs, i) -> new HoSoNam(
                rs.getLong(1), id, rs.getInt(2), rs.getString(3)), id).stream().findFirst();
    }

    @Override
    public List<QuaTrinh> khoaLichSu(long hoSo) {
        return jdbc.query("SELECT " + COT_LICH_SU + """
                FROM lich_su_xep_lop x JOIN lop_hoc l ON l.ma_dinh_danh = x.ma_lop
                WHERE x.ma_ho_so_hoc_sinh_theo_nam = ?
                ORDER BY x.ngay_bat_dau FOR UPDATE OF x
                """, (rs, i) -> docLichSu(rs), hoSo);
    }

    @Override
    public Optional<DiemDanh> timDiemDanhXungDot(long hoSo, long lopDich, LocalDate ngay) {
        return jdbc.query("""
                SELECT k.ma_dinh_danh, b.ngay_diem_danh, b.buoi_hoc
                FROM ket_qua_diem_danh k JOIN buoi_diem_danh b ON b.ma_dinh_danh = k.ma_buoi_diem_danh
                WHERE k.ma_ho_so_hoc_sinh_theo_nam = ? AND b.ma_lop <> ? AND b.ngay_diem_danh >= ?
                ORDER BY b.ngay_diem_danh, k.ma_dinh_danh LIMIT 1 FOR UPDATE
                """, (rs, i) -> new DiemDanh(rs.getLong(1), rs.getObject(2, LocalDate.class), rs.getString(3)),
                hoSo, lopDich, ngay).stream().findFirst();
    }

    @Override
    public int dongLop(long id, LocalDate ngay, int version) {
        return jdbc.update("""
                UPDATE lich_su_xep_lop SET ngay_ket_thuc = ?, phien_ban = phien_ban + 1
                WHERE ma_dinh_danh = ? AND phien_ban = ? AND ngay_ket_thuc IS NULL
                """, ngay, id, version);
    }

    @Override
    public void danhDauTongHopCu(long hoSo, int ky, boolean caKySau) {
        jdbc.update("""
                UPDATE ket_qua_tong_hop SET trang_thai = 'STALE', phien_ban = phien_ban + 1
                WHERE ma_ho_so_hoc_sinh_theo_nam = ? AND trang_thai IN ('DRAFT','FINAL')
                  AND (giai_doan_tong_hop IN ('YEAR', ?) OR (? AND giai_doan_tong_hop = 'HK2'))
                """, hoSo, "HK" + ky, caKySau);
    }
}
