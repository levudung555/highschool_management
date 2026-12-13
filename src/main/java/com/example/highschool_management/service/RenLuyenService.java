package com.example.highschool_management.service;

import com.example.highschool_management.dao.*;
import com.example.highschool_management.exception.LoiNamHoc;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.*;

@Service
@PreAuthorize("hasRole('TEACHER')")
@RequiredArgsConstructor
public class RenLuyenService {
    private final RenLuyenDao dao;
    private final DiemDanhDao giaoVien;
    private final HoSoHocSinhDao hoSo;
    private final PhanLopDao audit;
    private final ObjectMapper json;

    public record Ky(long id, int thuTu, LocalDate dau, LocalDate cuoi) {}
    public record Khoa(boolean comment, boolean rating) {}
    public record Dong(long studentYearId, String code, String name, String rating, String comment,
                       int version, int absences, String results) {}
    public record Phieu(Khoa locks, List<Dong> items) {}
    public record Sua(@Positive long studentYearId, @Pattern(regexp="T|K|D|CD") String rating,
                      @Size(max=2000) String comment, @NotNull @PositiveOrZero Integer version) {}
    public record YeuCau(@Positive long classId, @Positive long termId, @NotEmpty List<@NotNull @Valid Sua> items) {}

    private long chuNhiem(String user, long lop, long ky, boolean ghi) {
        return giaoVien.timGiaoVienChuNhiem(user,lop,ky,ghi).orElseThrow(() ->
                new LoiNamHoc(403,"FORBIDDEN","classId","Chỉ GVCN của lớp trong kỳ được thao tác"));
    }

    @Transactional(readOnly=true)
    public Phieu xem(long lop, long ky, String user) {
        chuNhiem(user,lop,ky,false);
        return new Phieu(dao.khoa(lop,ky,false),dao.danhSach(lop,dao.ky(lop,ky,false)));
    }

    @Transactional
    public Phieu luu(YeuCau req, String user) {
        var ky = dao.ky(req.classId(),req.termId(),true);
        long actor = chuNhiem(user,req.classId(),ky.id(),true);
        var khoa = dao.khoa(req.classId(),ky.id(),true);
        Map<Long,Dong> ds = new HashMap<>();
        for (var d : dao.danhSach(req.classId(),ky)) ds.put(d.studentYearId(),d);
        for (int i=0; i<req.items().size(); i++) {
            var sua = req.items().get(i);
            String field = "items[" + i + "].";
            var cu = ds.remove(sua.studentYearId());
            if (cu == null) throw new LoiNamHoc(422,"INVALID_STUDENT",field+"studentYearId","Học sinh trùng hoặc sai lớp");
            if (sua.version()!=cu.version()) throw new LoiNamHoc(409,"STALE_VERSION",field+"version","Hãy tải lại phiếu");
            // Trường bỏ qua giữ nguyên giá trị. Hai khóa độc lập do UC13 quản lý.
            if (sua.comment()!=null && khoa.comment()) throw new LoiNamHoc(409,"LOCKED",field+"comment","Nhận xét đã khóa");
            if (sua.rating()!=null && khoa.rating()) throw new LoiNamHoc(409,"LOCKED",field+"rating","Mức rèn luyện đã khóa");
            String muc = sua.rating()==null ? cu.rating() : sua.rating();
            String nx = sua.comment()==null ? cu.comment() : sua.comment().strip();
            if (Objects.equals(muc,cu.rating()) && Objects.equals(nx,cu.comment())) continue;
            dao.ghi(cu.studentYearId(),ky.id(),muc,nx,cu.version());
            hoSo.danhDauTongHopCu(cu.studentYearId(),ky.thuTu(),false);
            audit.ghiNhatKy(actor,"DANH_GIA_REN_LUYEN",cu.studentYearId(),cu.version()==0?"CREATE":"UPDATE",
                    json.writeValueAsString(Map.of("termId",ky.id(),"before",Arrays.asList(cu.rating(),cu.comment()),
                            "after",Arrays.asList(muc,nx))));
        }
        return new Phieu(khoa,dao.danhSach(req.classId(),ky));
    }
}
