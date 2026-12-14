package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.DangKyMonDao;
import com.example.highschool_management.dao.HoSoHocSinhDao;
import com.example.highschool_management.dao.HoSoHocSinhDao.BoLoc;
import com.example.highschool_management.dao.PhanLopDao;
import com.example.highschool_management.dto.request.*;
import com.example.highschool_management.dto.response.HoSoHocSinhResponse;
import com.example.highschool_management.dto.response.HoSoHocSinhResponse.*;
import com.example.highschool_management.dto.response.TrangKetQua;
import com.example.highschool_management.exception.LoiNamHoc;
import com.example.highschool_management.service.HoSoHocSinhService;
import com.example.highschool_management.service.NamHocWriteGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import java.util.*;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('OFFICE')")
@Transactional(readOnly = true)
public class HoSoHocSinhServiceImpl implements HoSoHocSinhService {
    private final HoSoHocSinhDao dao;
    private final DangKyMonDao mon;
    private final PhanLopDao lop;
    private final XuLyChuyenLop xuLy;
    private final ObjectMapper json;
    private final NamHocWriteGuard namHocWriteGuard;

    private long giaoVu(String user, boolean khoa) {
        return lop.giaoVu(user, khoa).orElseThrow(() ->
                new LoiNamHoc(403, "FORBIDDEN", "user", "Cần tài khoản giáo vụ đang hoạt động"));
    }

    @Override
    public TrangKetQua<KetQuaTim> tim(BoLoc loc, int page, int size, String user) {
        giaoVu(user, false);
        if (page < 0) throw new LoiNamHoc(422, "INVALID_PAGE", "page", "Số trang phải từ 0 trở lên");
        if (size < 1 || size > 100) throw new LoiNamHoc(422, "INVALID_SIZE", "size", "Chọn từ 1 đến 100 dòng");
        if (loc.grade() != null && (loc.grade() < 10 || loc.grade() > 12)) {
            throw new LoiNamHoc(422, "INVALID_GRADE", "grade", "Chọn khối 10, 11 hoặc 12");
        }
        return new TrangKetQua<>(dao.tim(loc, size, (long) page * size), dao.dem(loc), page, size);
    }

    private HocSinh hocSinh(long id, boolean khoa) {
        return dao.hocSinh(id, khoa).orElseThrow(() ->
                new LoiNamHoc(404, "STUDENT_NOT_FOUND", "id", "Không tìm thấy học sinh"));
    }

    @Override
    public HoSoHocSinhResponse xem(long id, Long yearId, String user) {
        giaoVu(user, false);
        return new HoSoHocSinhResponse(hocSinh(id, false), dao.quaTrinh(id, yearId));
    }

    @Override
    @Transactional
    public HocSinh sua(long id, long yearId, SuaHocSinhRequest request, String user) {
        long actor = giaoVu(user, true);
        namHocWriteGuard.kiemTraHocSinhTrongNam(id, yearId);
        HocSinh cu = hocSinh(id, true);
        if (cu.version() != request.version()) throw loiPhienBan("version");
        String ten = request.name() == null ? cu.name() : request.name().strip();
        if (ten.isBlank()) throw new LoiNamHoc(422, "INVALID_NAME", "name", "Họ tên không được để trống");

        // Bỏ qua trường không gửi. Chuỗi rỗng cho phép xóa thông tin liên hệ.
        var ngaySinh = request.birth() == null ? cu.birth() : request.birth();
        String lienHe = request.contact() == null ? cu.contact() : chuanHoa(request.contact());
        if (ten.equals(cu.name()) && ngaySinh.equals(cu.birth()) && Objects.equals(lienHe, cu.contact())) {
            return cu;
        }
        HocSinh moi = new HocSinh(id, cu.code(), ten, ngaySinh, lienHe, cu.version() + 1);
        if (dao.sua(moi, cu.version()) != 1) throw loiPhienBan("version");
        lop.ghiNhatKy(actor, "HOC_SINH", id, "UPDATE", json.writeValueAsString(Map.of("before", cu, "after", moi)));
        return moi;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ChuyenLop chuyen(ChuyenLopRequest request, String key, String user) {
        namHocWriteGuard.kiemTraHoSoNam(request.studentYearId());
        return xuLy.thucHien(request, key, giaoVu(user, true));
    }

    private DangKyMonDao.HocKy timKy(long id, long termId, boolean khoa) {
        return mon.timHocKy(id, termId, khoa).orElseThrow(() ->
                new LoiNamHoc(404, "STUDENT_TERM_NOT_FOUND", "termId", "Không có hồ sơ học sinh cho học kỳ này"));
    }

    @Override
    public List<DangKy> xemDangKy(long id, long termId, String user) {
        giaoVu(user, false);
        return mon.danhSach(timKy(id, termId, false).hoSo(), termId);
    }

    @Override
    @Transactional
    public List<DangKy> luuDangKy(long id, DangKyMonRequest request, String user) {
        long actor = giaoVu(user, true);
        long ky = request.termId();
        namHocWriteGuard.kiemTraHocKy(ky);
        var hocKy = timKy(id, ky, true);
        if (!"ACTIVE".equals(hocKy.trangThai())) {
            throw new LoiNamHoc(409, "INACTIVE_STUDENT_YEAR", "id", "Hồ sơ năm không hoạt động");
        }
        long hoSo = hocKy.hoSo();
        var truoc = mon.danhSach(hoSo, ky);
        Map<Long, DangKy> daDangKy = new HashMap<>();
        for (var item : truoc) daDangKy.put(item.subjectId(), item);
        Set<Long> duocHoc = mon.monDuocHoc(hoSo, ky);
        Set<Long> daGui = new HashSet<>();
        for (int i = 0; i < request.items().size(); i++) {
            var item = request.items().get(i);
            long ma = item.subjectId();
            String field = "items[" + i + "].";
            if (!daGui.add(ma)) {
                throw new LoiNamHoc(422, "DUPLICATE_SUBJECT", field + "subjectId", "Trùng môn trong yêu cầu");
            }
            String canCu = chuanHoa(item.basis());
            if ("MG".equals(item.status()) && canCu == null) {
                throw new LoiNamHoc(422, "BASIS_REQUIRED", field + "basis", "Miễn giảm cần có căn cứ");
            }
            DangKy cu = daDangKy.get(ma);
            // Môn chỉ có ở lớp cũ vẫn phải được đối chiếu dù đã chuyển trước đầu kỳ.
            if (!duocHoc.contains(ma) && (cu == null || !cu.needsReview())) {
                throw new LoiNamHoc(422, "INVALID_SUBJECT", field + "subjectId", "Môn không thuộc lớp trong kỳ");
            }
            if (cu == null) {
                if (item.version() != 0) throw loiPhienBan(field + "version");
                mon.them(hoSo, ky, ma, item.status(), canCu);
            } else if (mon.sua(hoSo, ky, ma, item.status(), canCu, item.version()) != 1) {
                throw loiPhienBan(field + "version");
            }
        }
        var sau = mon.danhSach(hoSo, ky);
        dao.danhDauTongHopCu(hoSo, hocKy.soThuTu(), false);
        lop.ghiNhatKy(actor, "HO_SO_HOC_SINH_THEO_NAM", hoSo, "UPDATE",
                json.writeValueAsString(Map.of("termId", ky, "before", truoc, "after", sau)));
        return sau;
    }

    private String chuanHoa(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    static LoiNamHoc loiPhienBan(String field) {
        return new LoiNamHoc(409, "VERSION_CONFLICT", field, "Dữ liệu đã thay đổi, hãy tải lại trước khi lưu");
    }
}
