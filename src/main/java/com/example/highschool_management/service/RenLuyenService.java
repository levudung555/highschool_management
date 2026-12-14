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
import java.math.BigDecimal;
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
    private final NamHocWriteGuard namHocWriteGuard;
    private final TinhKetQuaMonHocCalculator tinhMon;

    public record Ky(long id, int thuTu, LocalDate dau, LocalDate cuoi, String tenLop, String namHoc) {}
    public record Khoa(boolean comment, boolean rating) {}
    public record ThanhPhan(String cot, String giaTri, String ghiChu) {}
    public record KetQuaMon(long monId, String tenMon, String hinhThuc, String trangThai,
                            BigDecimal trungBinh, String ketQua, List<String> thieu, List<ThanhPhan> chiTiet) {}
    public record DiemCot(long studentYearId, long monId, String tenMon, String hinhThuc,
                          String trangThai, String maCotDiem, String loai, Integer diemNhan10,
                          String muc, String ghiChu) {}
    public record Dong(long studentYearId, String code, String name, String rating, String comment,
                       int version, int absences, List<KetQuaMon> results) {}
    public record Phieu(Khoa locks, List<Dong> items, Ky hocKy) {}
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
        Ky hocKy = dao.ky(lop,ky,false);
        var danhSach = dao.danhSach(lop,hocKy);
        var diem = dao.diemTheoMon(
                danhSach.stream().map(Dong::studentYearId).toList(), lop, ky);
        return new Phieu(dao.khoa(lop,ky,false),ganDiemTheoMon(danhSach,diem),hocKy);
    }

    @Transactional
    public Phieu luu(YeuCau req, String user) {
        namHocWriteGuard.kiemTraHocKy(req.termId());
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
        return xem(req.classId(), req.termId(), user);
    }

    private List<Dong> ganDiemTheoMon(List<Dong> hocSinh, List<DiemCot> cacCotDiem) {
        Map<Long, Map<Long, List<DiemCot>>> theoHocSinh = new HashMap<>();
        for (var cot : cacCotDiem) {
            var theoMon = theoHocSinh.computeIfAbsent(cot.studentYearId(), id -> new LinkedHashMap<>());
            theoMon.computeIfAbsent(cot.monId(), id -> new ArrayList<>()).add(cot);
        }

        List<Dong> ketQua = new ArrayList<>();
        for (var hs : hocSinh) {
            var theoMon = theoHocSinh.getOrDefault(hs.studentYearId(), Map.of());
            var cacMon = theoMon.values().stream().map(this::tinhKetQuaMon).toList();
            ketQua.add(new Dong(hs.studentYearId(), hs.code(), hs.name(), hs.rating(),
                    hs.comment(), hs.version(), hs.absences(), cacMon));
        }
        return ketQua;
    }

    private KetQuaMon tinhKetQuaMon(List<DiemCot> cacCot) {
        DiemCot mon = cacCot.getFirst();
        boolean diemSo = "NUMBER".equals(mon.hinhThuc());
        List<ThanhPhan> chiTiet = new ArrayList<>();
        List<String> thieu = new ArrayList<>();
        List<Integer> diem = new ArrayList<>();
        List<String> danhGia = new ArrayList<>();
        int soCotTx = 0;

        // Hàm tính học kỳ nhận toàn bộ TX trước, sau đó là một GK và một CK.
        for (String loai : List.of("TX", "GK", "CK")) {
            var nhom = cacCot.stream().filter(c -> loai.equals(c.loai())).toList();
            if ("TX".equals(loai)) soCotTx = nhom.size();
            if (diemSo && nhom.isEmpty()) {
                thieu.add(loai);
                continue;
            }
            if (diemSo && !"TX".equals(loai) && nhom.size() > 1) {
                thieu.add("cấu hình đúng một cột " + loai);
            }
            for (int i = 0; i < nhom.size(); i++) {
                DiemCot cot = nhom.get(i);
                String nhan = "TX".equals(loai) || nhom.size() > 1 ? loai + (i + 1) : loai;
                String giaTri = null;
                if (diemSo && cot.diemNhan10() != null) {
                    diem.add(cot.diemNhan10());
                    giaTri = BigDecimal.valueOf(cot.diemNhan10(), 1).toPlainString();
                } else if (!diemSo && cot.muc() != null && !cot.muc().isBlank()) {
                    giaTri = cot.muc();
                    danhGia.add(giaTri);
                }
                if (giaTri == null) thieu.add(nhan);
                chiTiet.add(new ThanhPhan(nhan, giaTri, cot.ghiChu()));
            }
        }

        BigDecimal trungBinh = null;
        String ketQua = null;
        if ("ACTIVE".equals(mon.trangThai()) && thieu.isEmpty()) {
            if (diemSo) trungBinh = tinhMon.tinhDiemHocKy(diem, soCotTx);
            else ketQua = tinhMon.tinhMonMuc(danhGia);
        }
        return new KetQuaMon(mon.monId(), mon.tenMon(), mon.hinhThuc(), mon.trangThai(),
                trungBinh, ketQua, thieu, chiTiet);
    }
}
