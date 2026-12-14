package com.example.highschool_management.dao.jdbc;

import com.example.highschool_management.dao.KetChuyenDao;
import com.example.highschool_management.dao.PhanLopDao.Mon;
import com.example.highschool_management.exception.LoiNamHoc;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class KetChuyenDaoImpl implements KetChuyenDao {
    private final JdbcTemplate jdbc;

    private static final String NAM = """
            SELECT n.ma_dinh_danh, n.ngay_bat_dau, n.ngay_ket_thuc, k.ngay_bat_dau, k.ngay_ket_thuc
            FROM nam_hoc n LEFT JOIN hoc_ky k ON k.ma_nam_hoc = n.ma_dinh_danh AND k.so_thu_tu_hoc_ky = 1
            """;

    @Override
    public Optional<Nam> namHoc(long id, boolean khoa) {
        return docNam(NAM + " WHERE n.ma_dinh_danh = ?", id, khoa);
    }

    @Override
    public Optional<Nam> namKeTiep(LocalDate cuoiNam, boolean khoa) {
        // ID có thể bị khuyết nên xác định năm kế tiếp bằng ngày, không cộng 1 vào ID.
        return docNam(NAM + " WHERE n.ngay_bat_dau > ? ORDER BY n.ngay_bat_dau LIMIT 1", cuoiNam, khoa);
    }

    private Optional<Nam> docNam(String sql, Object thamSo, boolean khoa) {
        return jdbc.query(sql + (khoa ? " FOR UPDATE" : ""), (rs, i) -> new Nam(
                rs.getLong(1), rs.getObject(2, LocalDate.class), rs.getObject(3, LocalDate.class),
                rs.getObject(4, LocalDate.class), rs.getObject(5, LocalDate.class)), thamSo).stream().findFirst();
    }

    @Override
    public List<Nguon> danhSachNguon(long lop, Nam nam, Long namDich, boolean khoa) {
        // Đọc bản chốt gần nhất, kể cả bản cũ, để tra cứu lịch sử năm học.
        // Việc thực hiện kết chuyển vẫn yêu cầu trạng thái FINAL ở bước kiểm tra.
        String sql = """
                SELECT h.ma_dinh_danh AS ho_so, h.ma_hoc_sinh, s.ma_nghiep_vu, s.ho_ten, h.trang_thai,
                       g.ma_dinh_danh AS tong_hop, g.phien_ban AS ban_chot,
                       g.trang_thai AS trang_thai_tong_hop, g.quyet_dinh_cuoi_nam,
                       d.ma_dinh_danh AS ho_so_dich, r.ma_dinh_danh AS ket_chuyen,
                       r.phien_ban AS ban_ket_chuyen, r.ma_lop_dich,
                       (r.ma_dinh_danh IS NOT NULL AND
                         (g.ma_dinh_danh IS NULL OR g.ma_dinh_danh <> r.ma_ket_qua_tong_hop)) AS doi_chieu
                FROM lich_su_xep_lop x
                JOIN ho_so_hoc_sinh_theo_nam h ON h.ma_dinh_danh = x.ma_ho_so_hoc_sinh_theo_nam
                JOIN hoc_sinh s ON s.ma_dinh_danh = h.ma_hoc_sinh
                LEFT JOIN ket_qua_tong_hop g ON g.ma_dinh_danh = (
                     SELECT g2.ma_dinh_danh
                     FROM ket_qua_tong_hop g2
                     WHERE g2.ma_ho_so_hoc_sinh_theo_nam = h.ma_dinh_danh
                       AND g2.ma_lop = x.ma_lop
                       AND g2.giai_doan_tong_hop = 'YEAR'
                       AND g2.trang_thai IN ('FINAL', 'STALE')
                     ORDER BY g2.lan_tong_hop DESC, g2.ma_dinh_danh DESC
                     LIMIT 1
                )
                LEFT JOIN ket_chuyen_nam_hoc r ON r.ma_ho_so_nam_nguon = h.ma_dinh_danh AND r.trang_thai = 'APPLIED'
                LEFT JOIN ho_so_hoc_sinh_theo_nam d ON d.ma_hoc_sinh = h.ma_hoc_sinh AND d.ma_nam_hoc = ?
                WHERE x.ma_lop = ? AND h.ma_nam_hoc = ? AND x.ngay_bat_dau <= ?
                  AND (x.ngay_ket_thuc IS NULL OR x.ngay_ket_thuc > ?)
                ORDER BY h.ma_dinh_danh
                """;
        return jdbc.query(sql + (khoa ? " FOR UPDATE" : ""), (rs, i) -> new Nguon(
                rs.getLong("ho_so"), rs.getLong("ma_hoc_sinh"), rs.getString("ma_nghiep_vu"),
                rs.getString("ho_ten"), rs.getString("trang_thai"), rs.getObject("tong_hop", Long.class),
                rs.getObject("ban_chot", Integer.class), rs.getString("trang_thai_tong_hop"),
                rs.getString("quyet_dinh_cuoi_nam"),
                rs.getObject("ho_so_dich", Long.class), rs.getObject("ket_chuyen", Long.class),
                rs.getObject("ban_ket_chuyen", Integer.class), rs.getObject("ma_lop_dich", Long.class),
                rs.getBoolean("doi_chieu")), namDich, lop, nam.id(), nam.ketThuc(), nam.ketThuc());
    }

    @Override
    public List<KetChuyenLichSu> danhSachKetChuyenDaApDung(long lop, Nam nam) {
        String sql = """
                SELECT h.ma_dinh_danh AS ho_so, s.ma_nghiep_vu, s.ho_ten,
                       g.ma_dinh_danh AS tong_hop, g.trang_thai AS trang_thai_tong_hop,
                       g.quyet_dinh_cuoi_nam, r.ma_dinh_danh AS ket_chuyen,
                       r.phien_ban AS ban_ket_chuyen, r.ma_lop_dich,
                       (g.trang_thai <> 'FINAL' OR hien_tai.ma_dinh_danh IS NULL
                           OR hien_tai.ma_dinh_danh <> r.ma_ket_qua_tong_hop) AS doi_chieu
                FROM ket_chuyen_nam_hoc r
                JOIN ket_qua_tong_hop g ON g.ma_dinh_danh = r.ma_ket_qua_tong_hop
                JOIN ho_so_hoc_sinh_theo_nam h ON h.ma_dinh_danh = r.ma_ho_so_nam_nguon
                JOIN hoc_sinh s ON s.ma_dinh_danh = h.ma_hoc_sinh
                LEFT JOIN ket_qua_tong_hop hien_tai
                    ON hien_tai.ma_ho_so_hoc_sinh_theo_nam = h.ma_dinh_danh
                   AND hien_tai.ma_lop = g.ma_lop
                   AND hien_tai.giai_doan_tong_hop = 'YEAR'
                   AND hien_tai.trang_thai = 'FINAL'
                WHERE g.ma_lop = ? AND h.ma_nam_hoc = ?
                  AND g.giai_doan_tong_hop = 'YEAR' AND r.trang_thai = 'APPLIED'
                ORDER BY s.ho_ten, s.ma_nghiep_vu
                """;
        return jdbc.query(sql, (rs, i) -> new KetChuyenLichSu(
                rs.getLong("ho_so"), rs.getString("ma_nghiep_vu"), rs.getString("ho_ten"),
                rs.getObject("tong_hop", Long.class), rs.getString("trang_thai_tong_hop"),
                rs.getString("quyet_dinh_cuoi_nam"), rs.getObject("ket_chuyen", Long.class),
                rs.getObject("ban_ket_chuyen", Integer.class), rs.getObject("ma_lop_dich", Long.class),
                rs.getBoolean("doi_chieu")), lop, nam.id());
    }

    @Override
    public long taoHoSo(long hocSinh, long namDich, long hoSoNguon) {
        return themVaLayId("""
                INSERT INTO ho_so_hoc_sinh_theo_nam
                    (ma_hoc_sinh, ma_nam_hoc, nguon_tiep_nhan, tham_chieu_ho_so_nguon, trang_thai)
                VALUES (?, ?, 'ROLLOVER', ?, 'ACTIVE')
                """, hocSinh, namDich, Long.toString(hoSoNguon));
    }

    @Override
    public long taoSuKien(long nguon, long dich, long tongHop, long lopDich) {
        return themVaLayId("""
                INSERT INTO ket_chuyen_nam_hoc
                    (ma_ho_so_nam_nguon, ma_ho_so_nam_dich, ma_ket_qua_tong_hop, ma_lop_dich, trang_thai)
                VALUES (?, ?, ?, ?, 'APPLIED')
                """, nguon, dich, tongHop, lopDich);
    }

    private long themVaLayId(String sql, Object... args) {
        var keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            return ps;
        }, keys);
        return Objects.requireNonNull(keys.getKey()).longValue();
    }

    @Override
    public void dangKyMon(long hoSo, long ketChuyen, List<Mon> mon) {
        if (mon.isEmpty()) return;
        jdbc.batchUpdate("""
                INSERT INTO dang_ky_hoc_mon
                    (ma_ho_so_hoc_sinh_theo_nam, ma_hoc_ky, ma_mon_hoc, trang_thai, ma_ket_chuyen)
                VALUES (?, ?, ?, 'ACTIVE', ?)
                """, mon, 100, (ps, m) -> {
            ps.setLong(1, hoSo);
            ps.setLong(2, m.ky());
            ps.setLong(3, m.mon());
            ps.setLong(4, ketChuyen);
        });
    }

    @Override
    public Optional<SuKien> timSuKien(long id, boolean khoa) {
        String sql = """
                SELECT r.ma_ho_so_nam_nguon, r.ma_ho_so_nam_dich, r.ma_lop_dich,
                       r.ma_ket_qua_tong_hop, s.ma_nghiep_vu, r.trang_thai, r.phien_ban
                FROM ket_chuyen_nam_hoc r
                JOIN ho_so_hoc_sinh_theo_nam h ON h.ma_dinh_danh = r.ma_ho_so_nam_nguon
                JOIN hoc_sinh s ON s.ma_dinh_danh = h.ma_hoc_sinh
                WHERE r.ma_dinh_danh = ?
                """;
        return jdbc.query(sql + (khoa ? " FOR UPDATE" : ""), (rs, i) -> new SuKien(
                id, rs.getLong(1), rs.getObject(2, Long.class), rs.getLong(3), rs.getLong(4),
                rs.getString(5), rs.getString(6), rs.getInt(7)), id).stream().findFirst();
    }

    @Override
    public boolean hoSoConNguyen(SuKien suKien) {
        String sql = """
                SELECT d.ma_dinh_danh
                FROM ho_so_hoc_sinh_theo_nam d JOIN ho_so_hoc_sinh_theo_nam n ON n.ma_hoc_sinh = d.ma_hoc_sinh
                WHERE n.ma_dinh_danh = ? AND d.ma_dinh_danh = ? AND d.nguon_tiep_nhan = 'ROLLOVER'
                  AND d.phien_ban = 1 AND d.trang_thai = 'ACTIVE'
                FOR UPDATE
                """;
        if (jdbc.queryForList(sql, Long.class, suKien.hoSoNguon(), suKien.hoSoDich()).isEmpty()) return false;

        var lichSu = jdbc.queryForList("""
                SELECT ma_lop = ? AND phien_ban = 1 AND ngay_ket_thuc IS NULL
                FROM lich_su_xep_lop WHERE ma_ho_so_hoc_sinh_theo_nam = ? FOR UPDATE
                """, Boolean.class, suKien.lopDich(), suKien.hoSoDich());
        if (lichSu.size() != 1 || !lichSu.getFirst()) return false;

        // Chặn hủy cả khi chỉ có một đăng ký do giáo vụ bổ sung hoặc thay đổi.
        return jdbc.queryForList("""
                SELECT ma_dinh_danh FROM dang_ky_hoc_mon WHERE ma_ho_so_hoc_sinh_theo_nam = ?
                  AND (ma_ket_chuyen IS NULL OR ma_ket_chuyen <> ? OR phien_ban <> 1
                       OR trang_thai <> 'ACTIVE' OR can_cu IS NOT NULL OR can_doi_chieu = TRUE)
                FOR UPDATE
                """, Long.class, suKien.hoSoDich(), suKien.id()).isEmpty();
    }

    @Override
    public Optional<String> lyDoChanHuy(long hoSo) {
        String lyDo = jdbc.queryForObject("""
                SELECT CASE
                  WHEN EXISTS (SELECT 1 FROM diem_hoc_sinh WHERE ma_ho_so_hoc_sinh_theo_nam = ?) THEN 'điểm'
                  WHEN EXISTS (SELECT 1 FROM ket_qua_diem_danh WHERE ma_ho_so_hoc_sinh_theo_nam = ?) THEN 'điểm danh'
                  WHEN EXISTS (SELECT 1 FROM danh_gia_ren_luyen WHERE ma_ho_so_hoc_sinh_theo_nam = ?) THEN 'rèn luyện'
                  WHEN EXISTS (SELECT 1 FROM ho_so_danh_gia_lai WHERE ma_ho_so_hoc_sinh_theo_nam = ?) THEN 'đánh giá lại'
                  WHEN EXISTS (SELECT 1 FROM ket_qua_tong_hop WHERE ma_ho_so_hoc_sinh_theo_nam = ?) THEN 'tổng hợp'
                  WHEN EXISTS (SELECT 1 FROM ket_chuyen_nam_hoc WHERE ma_ho_so_nam_nguon = ?) THEN 'kết chuyển tiếp'
                END
                """, String.class, hoSo, hoSo, hoSo, hoSo, hoSo, hoSo);
        return Optional.ofNullable(lyDo);
    }

    @Override
    public void huy(SuKien sk) {
        // Tách khóa ngoại trước, giữ sự kiện và kết quả năm nguồn để truy vết.
        int soDong = jdbc.update("""
                UPDATE ket_chuyen_nam_hoc SET trang_thai = 'CANCELLED', ma_ho_so_nam_dich = NULL,
                       phien_ban = phien_ban + 1
                WHERE ma_dinh_danh = ? AND trang_thai = 'APPLIED' AND phien_ban = ?
                """, sk.id(), sk.phienBan());
        if (soDong != 1) throw new LoiNamHoc(409, "VERSION_CONFLICT", "version", "Hãy tải lại kết chuyển");
        jdbc.update("""
                DELETE FROM dang_ky_hoc_mon WHERE ma_ho_so_hoc_sinh_theo_nam = ? AND ma_ket_chuyen = ?
                  AND phien_ban = 1 AND trang_thai = 'ACTIVE' AND can_cu IS NULL AND can_doi_chieu = FALSE
                """, sk.hoSoDich(), sk.id());
        int lichSu = jdbc.update("""
                DELETE FROM lich_su_xep_lop WHERE ma_ho_so_hoc_sinh_theo_nam = ? AND ma_lop = ?
                  AND phien_ban = 1 AND ngay_ket_thuc IS NULL
                """, sk.hoSoDich(), sk.lopDich());
        if (lichSu != 1 || jdbc.update("DELETE FROM ho_so_hoc_sinh_theo_nam WHERE ma_dinh_danh = ?", sk.hoSoDich()) != 1) {
            throw new LoiNamHoc(409, "TARGET_CHANGED", "id", "Hồ sơ năm đích đã thay đổi");
        }
    }
}
