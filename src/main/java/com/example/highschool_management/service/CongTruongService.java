package com.example.highschool_management.service;

import com.example.highschool_management.dao.PhanLopDao;
import com.example.highschool_management.exception.LoiNamHoc;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CongTruongService {
    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final PhanLopDao audit;
    private final ObjectMapper json;

    private record DanhTinh(long id, long staffId, String name, String role) {}
    public record PhanCong(long termId, long classId, String name, String subject) {}
    public record NguoiDung(long id, String login, String name, String role, List<PhanCong> assignments) {}
    public record TaiKhoan(long staffId, String name, String login, String role, boolean active, int version, String code) {}
    public record CanBoMoi(@NotBlank @Size(max=80) String code, @NotBlank @Size(max=200) String name) {}

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void themCanBo(CanBoMoi req, String user) {
        String code = req.code().strip();
        try {
            jdbc.update("INSERT INTO can_bo(ma_nghiep_vu,ho_ten) VALUES (?,?)", code, req.name().strip());
        } catch (DuplicateKeyException ex) {
            throw new LoiNamHoc(409,"STAFF_EXISTS","code","Mã cán bộ đã được sử dụng");
        }
        long id = jdbc.queryForObject("SELECT ma_dinh_danh FROM can_bo WHERE ma_nghiep_vu=?", Long.class, code);
        audit.ghiNhatKy(thongTin(user).id(),"CAN_BO",id,"CREATE",json.writeValueAsString(req));
    }
    public record CapQuyen(@NotBlank @Pattern(regexp="[a-zA-Z0-9_.-]{3,80}") String login,
                           @NotBlank @Pattern(regexp="OFFICE|TEACHER") String role,
                           @NotNull Boolean active, @NotNull @PositiveOrZero Integer version,
                           @Size(max=72) String password) {}

    public NguoiDung thongTin(String user) {
        var tk = jdbc.queryForObject("""
                SELECT t.ma_dinh_danh, c.ho_ten, t.vai_tro, t.ma_can_bo
                FROM tai_khoan t JOIN can_bo c ON t.ma_can_bo = c.ma_dinh_danh
                WHERE ten_dang_nhap = ? AND dang_hoat_dong = 1
                """, (rs,i) -> new DanhTinh(rs.getLong(1), rs.getLong(4), rs.getString(2), rs.getString(3)), user);
        List<PhanCong> ds = List.of();
        if ("TEACHER".equals(tk.role())) {
            ds = jdbc.query("""
                    SELECT p.ma_hoc_ky, p.ma_lop, l.ten, NULL
                    FROM phan_cong_chu_nhiem p JOIN lop_hoc l ON l.ma_dinh_danh=p.ma_lop
                    WHERE p.ma_can_bo=?
                    UNION ALL
                    SELECT m.ma_hoc_ky, m.ma_lop, l.ten, s.ten
                    FROM phan_cong_giang_day g JOIN mon_lop_hoc_ky m ON g.ma_mon_lop_hoc_ky=m.ma_dinh_danh
                    JOIN lop_hoc l ON l.ma_dinh_danh=m.ma_lop JOIN mon_hoc s ON s.ma_dinh_danh=m.ma_mon_hoc
                    WHERE g.ma_can_bo=?
                    """, (rs,i)-> new PhanCong(rs.getLong(1),rs.getLong(2),rs.getString(3),rs.getString(4)),
                    tk.staffId(),tk.staffId());
        }
        return new NguoiDung(tk.id(), user, tk.name(), tk.role(), ds);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<TaiKhoan> danhSach() {
        return jdbc.query("""
                SELECT c.ma_dinh_danh, c.ho_ten, t.ten_dang_nhap, t.vai_tro, t.dang_hoat_dong, t.phien_ban, c.ma_nghiep_vu
                FROM can_bo c LEFT JOIN tai_khoan t ON t.ma_can_bo=c.ma_dinh_danh ORDER BY c.ho_ten
                """, (rs,i)->new TaiKhoan(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4),
                rs.getBoolean(5),rs.getInt(6),rs.getString(7)));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void capQuyen(long id, CapQuyen req, String user) {
        long actor = thongTin(user).id();
        if (req.version() == 0) {
            if (req.password() == null || req.password().isBlank() || req.password().length() < 10
                    || req.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
                throw new LoiNamHoc(422,"INVALID_PASSWORD","password","Mật khẩu từ 10 ký tự và tối đa 72 byte");
            }
            try {
                int n = jdbc.update("""
                        INSERT INTO tai_khoan(ma_can_bo,ten_dang_nhap,mat_khau_da_bam,vai_tro,dang_hoat_dong)
                        SELECT ma_dinh_danh,?,?,?,? FROM can_bo WHERE ma_dinh_danh=?
                        """,req.login(),encoder.encode(req.password()),req.role(),req.active(),id);
                if (n != 1) throw new LoiNamHoc(404,"STAFF_NOT_FOUND","staffId","Không tìm thấy cán bộ");
            } catch (DuplicateKeyException e) {
                throw new LoiNamHoc(409,"ACCOUNT_EXISTS","login","Cán bộ hoặc tên đăng nhập đã có tài khoản");
            }
        } else {
            int n = jdbc.update("""
                    UPDATE tai_khoan SET vai_tro=?, dang_hoat_dong=?, phien_ban=phien_ban+1
                    WHERE ma_can_bo=? AND phien_ban=? AND ten_dang_nhap=? AND vai_tro <> 'ADMIN'
                    """,req.role(),req.active(),id,req.version(),req.login());
            if (n != 1) throw new LoiNamHoc(409,"ACCOUNT_CHANGED","version","Không thể đổi quyền. Hãy tải lại");
        }
        audit.ghiNhatKy(actor,"CAN_BO",id,"ACCOUNT",json.writeValueAsString(
                Map.of("login",req.login(),"role",req.role(),"active",req.active())));
    }
}
