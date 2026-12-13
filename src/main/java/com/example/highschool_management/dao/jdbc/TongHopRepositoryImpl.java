package com.example.highschool_management.dao.jdbc;

import com.example.highschool_management.dao.TongHopRepository;
import java.time.LocalDate;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Repository
public class TongHopRepositoryImpl implements TongHopRepository {
    private final JdbcTemplate jdbc;
    private final TongHopCourseReader courseReader;
    private final TongHopAttendanceReader attendanceReader;
    private final ThreadLocal<Set<String>> heldIdLocks = ThreadLocal.withInitial(HashSet::new);

    public TongHopRepositoryImpl(
            JdbcTemplate jdbc,
            TongHopCourseReader courseReader,
            TongHopAttendanceReader attendanceReader) {
        this.jdbc = jdbc;
        this.courseReader = courseReader;
        this.attendanceReader = attendanceReader;
    }

    @Override
    public Optional<Map<String, Object>> layPhamVi(long lop) {
        String sql =
                """
                SELECT l.ma_dinh_danh ma_lop,l.phien_ban version_lop,l.ten ten_lop,l.khoi_lop,l.ma_nam_hoc,
                       n.phien_ban version_nam_hoc,n.ma_nghiep_vu nam_hoc,
                       n.ngay_bat_dau nam_bat_dau,n.ngay_ket_thuc nam_ket_thuc,
                       h1.ma_dinh_danh hk1,h1.phien_ban version_hk1,
                       h1.ngay_bat_dau hk1_bat_dau,h1.ngay_ket_thuc hk1_ket_thuc,
                       h2.ma_dinh_danh hk2,h2.phien_ban version_hk2,
                       h2.ngay_bat_dau hk2_bat_dau,h2.ngay_ket_thuc hk2_ket_thuc
                FROM lop_hoc l JOIN nam_hoc n ON n.ma_dinh_danh=l.ma_nam_hoc
                LEFT JOIN hoc_ky h1 ON h1.ma_nam_hoc=n.ma_dinh_danh AND h1.so_thu_tu_hoc_ky=1
                LEFT JOIN hoc_ky h2 ON h2.ma_nam_hoc=n.ma_dinh_danh AND h2.so_thu_tu_hoc_ky=2
                WHERE l.ma_dinh_danh=?
                """;
        return jdbc.query(sql, rs -> rs.next() ? Optional.of(map(rs)) : Optional.empty(), lop);
    }

    @Override
    public List<Map<String, Object>> layHocSinh(long lop, long nam, LocalDate ngay) {
        return jdbc.query(
                """
                SELECT DISTINCT hs.ma_ho_so_hoc_sinh_theo_nam ma_ho_so,
                       hs.phien_ban version_lich_su_xep_lop,
                       h.phien_ban version_ho_so,s.ma_dinh_danh ma_hoc_sinh,
                       s.phien_ban version_hoc_sinh,s.ma_nghiep_vu,s.ho_ten
                FROM lich_su_xep_lop hs
                JOIN ho_so_hoc_sinh_theo_nam h ON h.ma_dinh_danh=hs.ma_ho_so_hoc_sinh_theo_nam
                JOIN hoc_sinh s ON s.ma_dinh_danh=h.ma_hoc_sinh
                WHERE hs.ma_lop=? AND h.ma_nam_hoc=? AND h.trang_thai='ACTIVE'
                  AND hs.ngay_bat_dau<=? AND (hs.ngay_ket_thuc IS NULL OR ?<hs.ngay_ket_thuc)
                ORDER BY s.ho_ten,hs.ma_ho_so_hoc_sinh_theo_nam
                """,
                (rs, n) -> map(rs),
                lop,
                nam,
                ngay,
                ngay);
    }

    @Override
    public List<Map<String, Object>> layMonVaDiem(
            List<Long> hs, long hk1, long hk2, LocalDate ngay) {
        return courseReader.layMonVaDiem(hs, hk1, hk2, ngay);
    }

    @Override
    public List<Map<String, Object>> layRenLuyen(List<Long> hs, long hk1, long hk2) {
        if (hs.isEmpty()) return List.of();
        String sql =
                """
                SELECT ma_ho_so_hoc_sinh_theo_nam ma_ho_so,phien_ban version_ren_luyen,
                       ma_hoc_ky,muc_ren_luyen,nhan_xet
                FROM danh_gia_ren_luyen
                WHERE ma_ho_so_hoc_sinh_theo_nam IN (%s) AND ma_hoc_ky IN (?,?)
                """
                        .formatted(marks(hs.size()));
        return jdbc.query(sql, (rs, n) -> map(rs), args(hs, hk1, hk2));
    }

    @Override
    public List<Map<String, Object>> layChuyenCan(
            List<Long> hs, long nam, LocalDate batDau, LocalDate chot) {
        return attendanceReader.layChuyenCan(hs, nam, batDau, chot);
    }

    @Override
    public List<Map<String, Object>> layDanhGiaLai(List<Long> hs) {
        if (hs.isEmpty()) return List.of();
        String sql =
                """
                SELECT ma_dinh_danh,phien_ban,ma_ho_so_hoc_sinh_theo_nam ma_ho_so,ma_mon_hoc,
                       loai,gia_tri_danh_gia,can_cu,ma_tai_khoan_nguoi_duyet
                FROM ho_so_danh_gia_lai
                WHERE ma_ho_so_hoc_sinh_theo_nam IN (%s)
                ORDER BY ma_dinh_danh
                """
                        .formatted(marks(hs.size()));
        return jdbc.query(sql, (rs, n) -> map(rs), hs.toArray());
    }

    @Override
    public boolean daKetChuyen(long hoSo) {
        return Boolean.TRUE.equals(
                jdbc.queryForObject(
                        """
                SELECT EXISTS(
                    SELECT 1 FROM ket_chuyen_nam_hoc
                    WHERE ma_ho_so_nam_nguon=? AND trang_thai='APPLIED')
                """,
                        Boolean.class,
                        hoSo));
    }

    @Override
    public Optional<Map<String, Object>> layHoSo(long hoSo) {
        List<Map<String, Object>> rows =
                jdbc.query(
                        """
                SELECT ma_dinh_danh ma_ho_so,ma_nam_hoc,trang_thai
                FROM ho_so_hoc_sinh_theo_nam WHERE ma_dinh_danh=?
                """,
                        (rs, n) -> map(rs),
                        hoSo);
        return rows.stream().findFirst();
    }

    @Override
    public Optional<Map<String, Object>> layMonTheoHoSoVaNam(long hoSo, long mon) {
        List<Map<String, Object>> rows =
                jdbc.query(
                        """
                SELECT DISTINCT m.ma_dinh_danh ma_mon,m.hinh_thuc_danh_gia
                FROM mon_hoc m
                JOIN dang_ky_hoc_mon d ON d.ma_mon_hoc=m.ma_dinh_danh
                WHERE d.ma_ho_so_hoc_sinh_theo_nam=? AND m.ma_dinh_danh=?
                """,
                        (rs, n) -> map(rs),
                        hoSo,
                        mon);
        return rows.stream().findFirst();
    }

    @Override
    public Optional<String> laySnapshotYearMoiNhat(long hoSo) {
        List<String> rows =
                jdbc.query(
                        """
                SELECT du_lieu_tai_lan_tong_hop
                FROM ket_qua_tong_hop
                WHERE ma_ho_so_hoc_sinh_theo_nam=? AND giai_doan_tong_hop='YEAR'
                  AND trang_thai IN ('FINAL','STALE')
                ORDER BY lan_tong_hop DESC LIMIT 1
                """,
                        (rs, n) -> rs.getString(1),
                        hoSo);
        return rows.stream().findFirst();
    }

    @Override
    public void danhDauYearStale(long hoSo) {
        jdbc.update(
                """
                UPDATE ket_qua_tong_hop
                SET trang_thai='STALE',phien_ban=phien_ban+1
                WHERE ma_ho_so_hoc_sinh_theo_nam=? AND giai_doan_tong_hop='YEAR'
                  AND trang_thai IN ('DRAFT','FINAL')
                """,
                hoSo);
    }

    @Override
    public int lanTongHopKeTiep(long hoSo, String stage) {
        Integer lastRun =
                jdbc.queryForObject(
                        """
                SELECT MAX(lan_tong_hop)
                FROM ket_qua_tong_hop
                WHERE ma_ho_so_hoc_sinh_theo_nam=? AND giai_doan_tong_hop=?
                """,
                        Integer.class,
                        hoSo,
                        stage);
        return lastRun == null ? 1 : lastRun + 1;
    }

    @Override
    public void khoaHoSo(long hoSo) {
        jdbc.queryForObject(
                """
                SELECT ma_dinh_danh FROM ho_so_hoc_sinh_theo_nam
                WHERE ma_dinh_danh=? FOR UPDATE
                """,
                Long.class,
                hoSo);
    }

    @Override
    public Optional<Map<String, Object>> timYeuCau(long account, String path, String key) {
        List<Map<String, Object>> rows =
                jdbc.query(
                        """
                SELECT ma_bam_noi_dung_yeu_cau,noi_dung_phan_hoi
                FROM nhat_ky_yeu_cau
                WHERE ma_tai_khoan_nguoi_thuc_hien=?
                  AND duong_dan_xu_ly=? AND khoa_chong_lap_yeu_cau=?
                """,
                        (rs, n) -> map(rs),
                        account,
                        path,
                        key);
        return rows.stream().findFirst();
    }

    @Override
    public void khoaYeuCau(String username, String path, String key) {
        String input = username + "|" + path + "|" + key;
        String suffix =
                UUID.nameUUIDFromBytes(input.getBytes(java.nio.charset.StandardCharsets.UTF_8))
                        .toString()
                        .replace("-", "");
        acquireNamedLock("uc09:req:" + suffix);
    }

    @Override
    public long luuTongHop(
            long hs,
            long lop,
            String stage,
            int lan,
            String status,
            String snapshot,
            String decision) {
        long id = nextId("ket_qua_tong_hop");
        jdbc.update(
                """
                INSERT INTO ket_qua_tong_hop
                    (ma_dinh_danh,phien_ban,ma_ho_so_hoc_sinh_theo_nam,ma_lop,
                     giai_doan_tong_hop,lan_tong_hop,trang_thai,
                     du_lieu_tai_lan_tong_hop,quyet_dinh_cuoi_nam)
                VALUES (?,1,?,?,?,?,?,?,?)
                """,
                id,
                hs,
                lop,
                stage,
                lan,
                status,
                snapshot,
                decision);
        return id;
    }

    @Override
    public void chuyenFinalThanhStale(long hs, String stage) {
        jdbc.update(
                """
                UPDATE ket_qua_tong_hop
                SET trang_thai='STALE',phien_ban=phien_ban+1
                WHERE ma_ho_so_hoc_sinh_theo_nam=?
                  AND giai_doan_tong_hop=? AND trang_thai='FINAL'
                """,
                hs,
                stage);
    }

    @Override
    public void ghiYeuCau(long account, String path, String key, String hash, String response) {
        jdbc.update(
                """
                INSERT INTO nhat_ky_yeu_cau
                    (phien_ban,ma_tai_khoan_nguoi_thuc_hien,duong_dan_xu_ly,
                     khoa_chong_lap_yeu_cau,ma_bam_noi_dung_yeu_cau,noi_dung_phan_hoi)
                VALUES (1,?,?,?,?,?)
                """,
                account,
                path,
                key,
                hash,
                response);
    }

    @Override
    public long luuDanhGiaLai(
            long hs, Long mon, String loai, String giaTri, String canCu, long account) {
        long id = nextId("ho_so_danh_gia_lai");
        jdbc.update(
                """
                INSERT INTO ho_so_danh_gia_lai
                    (ma_dinh_danh,phien_ban,ma_ho_so_hoc_sinh_theo_nam,ma_mon_hoc,
                     loai,gia_tri_danh_gia,can_cu,ma_tai_khoan_nguoi_duyet)
                VALUES (?,1,?,?,?,?,?,?)
                """,
                id,
                hs,
                mon,
                loai,
                giaTri,
                canCu,
                account);
        return id;
    }

    private long nextId(String table) {
        String lock = "highschool_management:uc09:id:" + table;
        Set<String> held = heldIdLocks.get();
        acquireNamedLock(lock);
        Long lastId = jdbc.queryForObject("SELECT MAX(ma_dinh_danh) FROM " + table, Long.class);
        long id = lastId == null ? 1 : lastId + 1;
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            try {
                jdbc.queryForObject("SELECT RELEASE_LOCK(?)", Integer.class, lock);
            } finally {
                held.remove(lock);
                if (held.isEmpty()) heldIdLocks.remove();
            }
        }
        return id;
    }

    private void acquireNamedLock(String lock) {
        Set<String> held = heldIdLocks.get();
        if (held.contains(lock)) return;
        Integer acquired = jdbc.queryForObject("SELECT GET_LOCK(?,30)", Integer.class, lock);
        if (!Integer.valueOf(1).equals(acquired)) {
            throw new IllegalStateException("Không lấy được khóa giao dịch UC09");
        }
        held.add(lock);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCompletion(int status) {
                            try {
                                jdbc.queryForObject("SELECT RELEASE_LOCK(?)", Integer.class, lock);
                            } finally {
                                held.remove(lock);
                                if (held.isEmpty()) heldIdLocks.remove();
                            }
                        }
                    });
        }
    }

    private static Map<String, Object> map(java.sql.ResultSet result) throws java.sql.SQLException {
        Map<String, Object> row = new LinkedHashMap<>();
        var metadata = result.getMetaData();
        for (int i = 1; i <= metadata.getColumnCount(); i++) {
            row.put(metadata.getColumnLabel(i), result.getObject(i));
        }
        return row;
    }

    private static String marks(int count) {
        return String.join(",", Collections.nCopies(count, "?"));
    }

    private static Object[] args(List<Long> ids, long hk1, long hk2) {
        List<Object> arguments = new ArrayList<>(ids);
        arguments.add(hk1);
        arguments.add(hk2);
        return arguments.toArray();
    }
}
