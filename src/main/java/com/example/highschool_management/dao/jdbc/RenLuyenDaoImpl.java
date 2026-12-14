package com.example.highschool_management.dao.jdbc;

import com.example.highschool_management.dao.RenLuyenDao;
import com.example.highschool_management.service.RenLuyenService.*;
import com.example.highschool_management.exception.LoiNamHoc;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class RenLuyenDaoImpl implements RenLuyenDao {
    private final JdbcTemplate jdbc;
    private final Clock clock;

    public Ky ky(long lop, long ky, boolean khoa) {
        String sql = """
                SELECT k.so_thu_tu_hoc_ky, k.ngay_bat_dau, k.ngay_ket_thuc, l.ten, n.ma_nghiep_vu
                FROM lop_hoc l
                JOIN hoc_ky k ON k.ma_nam_hoc=l.ma_nam_hoc
                JOIN nam_hoc n ON n.ma_dinh_danh=l.ma_nam_hoc
                WHERE l.ma_dinh_danh=? AND k.ma_dinh_danh=?
                """;
        return jdbc.query(sql + (khoa ? " FOR UPDATE" : ""), (rs,i)->new Ky(ky,rs.getInt(1),
                rs.getObject(2,LocalDate.class),rs.getObject(3,LocalDate.class),
                rs.getString(4),rs.getString(5)),lop,ky).stream().findFirst()
                .orElseThrow(()->new LoiNamHoc(422,"INVALID_TERM","termId","Lớp và học kỳ không cùng năm"));
    }

    public Khoa khoa(long lop, long ky, boolean ghi) {
        String sql = "SELECT khoa_nhan_xet,khoa_muc_ren_luyen FROM khoa_danh_gia_ren_luyen WHERE ma_lop=? AND ma_hoc_ky=?";
        return jdbc.query(sql + (ghi ? " FOR UPDATE" : ""),(rs,i)->new Khoa(rs.getBoolean(1),rs.getBoolean(2)),
                lop,ky).stream().findFirst().orElse(new Khoa(false,false));
    }

    public List<Dong> danhSach(long lop, Ky ky) {
        LocalDate ngay = LocalDate.now(clock);
        if (ngay.isAfter(ky.cuoi())) ngay = ky.cuoi();
        if (ngay.isBefore(ky.dau())) ngay = ky.dau();
        return jdbc.query("""
                SELECT h.ma_dinh_danh,s.ma_nghiep_vu,s.ho_ten,r.muc_ren_luyen,r.nhan_xet,COALESCE(r.phien_ban,0),
                  (SELECT COUNT(*) FROM ket_qua_diem_danh d JOIN buoi_diem_danh b ON d.ma_buoi_diem_danh=b.ma_dinh_danh
                   WHERE d.ma_ho_so_hoc_sinh_theo_nam=h.ma_dinh_danh AND b.ngay_diem_danh BETWEEN ? AND ?
                     AND b.tinh_vao_chuyen_can_ca_nam=1 AND d.trang_thai IN ('P','K'))
                FROM lich_su_xep_lop x JOIN ho_so_hoc_sinh_theo_nam h ON x.ma_ho_so_hoc_sinh_theo_nam=h.ma_dinh_danh
                JOIN hoc_sinh s ON s.ma_dinh_danh=h.ma_hoc_sinh
                LEFT JOIN danh_gia_ren_luyen r ON r.ma_ho_so_hoc_sinh_theo_nam=h.ma_dinh_danh AND r.ma_hoc_ky=?
                WHERE x.ma_lop=? AND x.ngay_bat_dau<=? AND (x.ngay_ket_thuc IS NULL OR x.ngay_ket_thuc>?)
                ORDER BY s.ho_ten,h.ma_dinh_danh
                """,(rs,i)->new Dong(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4),
                rs.getString(5),rs.getInt(6),rs.getInt(7),List.of()),ky.dau(),ngay,ky.id(),lop,ngay,ngay);
    }

    public List<DiemCot> diemTheoMon(List<Long> hoSoNamIds, long lopId, long hocKyId) {
        if (hoSoNamIds.isEmpty()) return List.of();

        String placeholders = String.join(",", java.util.Collections.nCopies(hoSoNamIds.size(), "?"));
        // Lấy cả cột chưa nhập để phân biệt điểm 0 với điểm còn thiếu.
        String sql = """
                SELECT h.ma_dinh_danh AS ho_so, m.ma_dinh_danh AS mon, m.ten,
                       m.hinh_thuc_danh_gia, dk.trang_thai, c.ma_nghiep_vu, c.loai,
                       p.diem_so_nhan_10, p.ket_qua_dat_hoac_chua_dat, p.ghi_chu
                FROM ho_so_hoc_sinh_theo_nam h
                JOIN mon_lop_hoc_ky ml ON ml.ma_lop = ? AND ml.ma_hoc_ky = ?
                JOIN mon_hoc m ON m.ma_dinh_danh = ml.ma_mon_hoc
                LEFT JOIN dang_ky_hoc_mon dk ON dk.ma_ho_so_hoc_sinh_theo_nam = h.ma_dinh_danh
                    AND dk.ma_hoc_ky = ml.ma_hoc_ky AND dk.ma_mon_hoc = ml.ma_mon_hoc
                LEFT JOIN cot_diem_ap_dung_cho_lop a ON a.ma_mon_lop_hoc_ky = ml.ma_dinh_danh
                LEFT JOIN cot_diem c ON c.ma_dinh_danh = a.ma_cot_diem
                    AND c.ma_hoc_ky = ml.ma_hoc_ky AND c.ma_mon_hoc = ml.ma_mon_hoc
                LEFT JOIN diem_hoc_sinh p ON p.ma_ho_so_hoc_sinh_theo_nam = h.ma_dinh_danh
                    AND p.ma_cot_diem = c.ma_dinh_danh
                WHERE h.ma_dinh_danh IN (%s)
                ORDER BY m.ten, m.ma_dinh_danh, c.ma_nghiep_vu
                """.formatted(placeholders);

        var params = new java.util.ArrayList<Object>();
        params.add(lopId);
        params.add(hocKyId);
        params.addAll(hoSoNamIds);
        return jdbc.query(sql, (rs, row) -> new DiemCot(
                rs.getLong("ho_so"), rs.getLong("mon"), rs.getString("ten"),
                rs.getString("hinh_thuc_danh_gia"), rs.getString("trang_thai"),
                rs.getString("ma_nghiep_vu"), rs.getString("loai"),
                rs.getObject("diem_so_nhan_10", Integer.class),
                rs.getString("ket_qua_dat_hoac_chua_dat"), rs.getString("ghi_chu")), params.toArray());
    }

    public void ghi(long hoSo, long ky, String muc, String nhanXet, int version) {
        if (version == 0) {
            jdbc.update("""
                    INSERT INTO danh_gia_ren_luyen(ma_ho_so_hoc_sinh_theo_nam,ma_hoc_ky,muc_ren_luyen,nhan_xet)
                    VALUES (?,?,?,?)
                    """,hoSo,ky,muc,nhanXet);
        } else if (jdbc.update("""
                UPDATE danh_gia_ren_luyen SET muc_ren_luyen=?,nhan_xet=?,phien_ban=phien_ban+1
                WHERE ma_ho_so_hoc_sinh_theo_nam=? AND ma_hoc_ky=? AND phien_ban=?
                """,muc,nhanXet,hoSo,ky,version) != 1) {
            throw new LoiNamHoc(409,"STALE_VERSION","version","Phiếu đã thay đổi, hãy tải lại");
        }
    }
}
