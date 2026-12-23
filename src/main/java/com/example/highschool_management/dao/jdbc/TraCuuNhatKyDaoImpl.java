package com.example.highschool_management.dao.jdbc;

import com.example.highschool_management.dao.TraCuuNhatKyDao;
import com.example.highschool_management.dto.request.LocNhatKy;
import com.example.highschool_management.dto.response.NhatKyResponse;
import com.example.highschool_management.dto.response.NhatKyResponse.Dong;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.*;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class TraCuuNhatKyDaoImpl implements TraCuuNhatKyDao {
    private final NamedParameterJdbcTemplate jdbc;
    private static final ZoneId VIET_NAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String COLUMNS = """
            SELECT n.ma_dinh_danh, n.thoi_diem_ghi_utc, t.ten_dang_nhap, c.ho_ten,
                   n.loai_doi_tuong, n.khoa_dinh_danh_doi_tuong, n.thao_tac
            """;
    // Cùng giới hạn người thực hiện cho danh sách, bộ lọc, tổng số và chi tiết.
    private static final String SCOPE = """
             FROM nhat_ky_thay_doi n
             JOIN tai_khoan t ON t.ma_dinh_danh=n.ma_tai_khoan_nguoi_thuc_hien
             JOIN can_bo c ON c.ma_dinh_danh=t.ma_can_bo
             WHERE (:admin=1 OR n.ma_tai_khoan_nguoi_thuc_hien=:accountId)
            """;

    private MapSqlParameterSource params(PhamVi scope) {
        return new MapSqlParameterSource("accountId", scope.accountId())
                .addValue("admin", scope.admin() ? 1 : 0);
    }

    private Dong dong(ResultSet rs, int row) throws SQLException {
        return new Dong(rs.getLong(1), rs.getObject(2, LocalDateTime.class).toInstant(ZoneOffset.UTC),
                rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6), rs.getString(7));
    }

    @Override
    public Optional<BuoiDiemDanh> timBuoiDiemDanh(long id) {
        String sql = """
                SELECT b.ma_lop, l.ten, b.ngay_diem_danh, b.buoi_hoc
                FROM buoi_diem_danh b
                JOIN lop_hoc l ON l.ma_dinh_danh = b.ma_lop
                WHERE b.ma_dinh_danh = :id
                """;
        return jdbc.query(sql, Map.of("id", id), (rs, i) -> new BuoiDiemDanh(
                rs.getLong(1), rs.getString(2), rs.getObject(3, LocalDate.class), rs.getString(4)))
                .stream().findFirst();
    }

    private LocalDateTime dauNgayUtc(LocalDate day) {
        return day.atStartOfDay(VIET_NAM).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    @Override
    public NhatKyResponse tim(PhamVi scope, LocNhatKy f) {
        var args = params(scope);
        var entities = jdbc.queryForList("SELECT DISTINCT n.loai_doi_tuong " + SCOPE + " ORDER BY 1", args, String.class);
        var actions = jdbc.queryForList("SELECT DISTINCT n.thao_tac " + SCOPE + " ORDER BY 1", args, String.class);
        String where = SCOPE;
        if (f.from() != null) {
            where += " AND n.thoi_diem_ghi_utc >= :start";
            args.addValue("start", dauNgayUtc(f.from()));
        }
        if (f.to() != null) {
            // Dùng đầu ngày kế tiếp để không bỏ sót phần microsecond cuối ngày.
            where += " AND n.thoi_diem_ghi_utc < :end";
            args.addValue("end", dauNgayUtc(f.to().plusDays(1)));
        }
        if (f.actor() != null && !f.actor().isBlank()) {
            where += " AND (LOCATE(LOWER(:actor),LOWER(t.ten_dang_nhap))>0 OR LOCATE(LOWER(:actor),LOWER(c.ho_ten))>0)";
            args.addValue("actor", f.actor().strip());
        }
        if (f.entity() != null && !f.entity().isBlank()) {
            where += " AND n.loai_doi_tuong=:entity";
            args.addValue("entity", f.entity());
        }
        if (f.action() != null && !f.action().isBlank()) {
            where += " AND n.thao_tac=:action";
            args.addValue("action", f.action());
        }
        if (f.q() != null && !f.q().isBlank()) {
            where += " AND LOCATE(LOWER(:q),LOWER(CONCAT_WS(' ',n.ma_dinh_danh,n.khoa_dinh_danh_doi_tuong,n.loai_doi_tuong,n.thao_tac)))>0";
            args.addValue("q", f.q().strip());
        }
        long total = jdbc.queryForObject("SELECT COUNT(*) " + where, args, Long.class);
        args.addValue("size", f.size()).addValue("offset", (long) f.page() * f.size());
        var rows = jdbc.query(COLUMNS + where +
                " ORDER BY n.thoi_diem_ghi_utc DESC, n.ma_dinh_danh DESC LIMIT :size OFFSET :offset",
                args, this::dong);
        return new NhatKyResponse(rows, total, f.page(), f.size(), entities, actions);
    }

    @Override
    public Optional<BanGhi> chiTiet(PhamVi scope, long id) {
        String sql = COLUMNS + ", n.noi_dung_thay_doi " + SCOPE + " AND n.ma_dinh_danh=:id";
        return jdbc.query(sql, params(scope).addValue("id", id),
                (rs, i) -> new BanGhi(dong(rs, i), rs.getString(8))).stream().findFirst();
    }
}
