package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.TiepNhanHocSinhDao;
import com.example.highschool_management.dto.request.TiepNhanHangLoatRequest;
import com.example.highschool_management.dto.response.KetQuaTiepNhanHangLoat;
import com.example.highschool_management.dto.response.KetQuaTiepNhanHangLoat.ChiTiet;
import com.example.highschool_management.dto.response.KetQuaTiepNhanHangLoat.TrangThai;
import com.example.highschool_management.dto.response.TiepNhanHocSinhResponse;
import com.example.highschool_management.exception.LoiNamHoc;
import com.example.highschool_management.service.TiepNhanHangLoatService;
import com.example.highschool_management.service.TiepNhanHocSinhService;
import com.example.highschool_management.service.NamHocWriteGuard;
import com.example.highschool_management.utils.HocSinhExcel;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Map;
import java.math.BigDecimal;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('OFFICE')")
public class TiepNhanHangLoatServiceImpl implements TiepNhanHangLoatService {
    private final TiepNhanHocSinhDao dao;
    private final TiepNhanHocSinhService tiepNhan;
    private final HocSinhExcel excel;
    private final NamHocWriteGuard namHocWriteGuard;

    @Override
    public byte[] taiFileMau(String tenDangNhap) {
        kiemTraGiaoVu(tenDangNhap);
        return excel.taoFileMau();
    }

    @Override
    public KetQuaTiepNhanHangLoat tiepNhanHangLoat(
            long maNamHoc, TiepNhanHangLoatRequest request, String tenDangNhap
    ) {
        kiemTraDieuKien(maNamHoc, tenDangNhap);
        var daChon = new HashSet<Long>();
        Map<Long, BigDecimal> diem = request.diemTheoId() == null ? Map.of() : request.diemTheoId();
        if (!new HashSet<>(request.danhSachMaHocSinh()).containsAll(diem.keySet())) {
            throw new LoiNamHoc(422, "UNKNOWN_STUDENT", "diemTheoId", "Có điểm của học sinh chưa chọn");
        }
        var ketQua = new ArrayList<ChiTiet>();
        for (Long id : request.danhSachMaHocSinh()) {
            int dong = ketQua.size() + 1;
            if (!daChon.add(id)) {
                ketQua.add(new ChiTiet(dong, id, null, TrangThai.ERROR, "ID bị lặp trong danh sách"));
                continue;
            }
            ketQua.add(xuLyDong(dong, id, null,
                    () -> tiepNhan.tiepNhanTheoId(maNamHoc, id, diem.get(id), tenDangNhap)));
        }
        return KetQuaTiepNhanHangLoat.tongHop(ketQua);
    }

    @Override
    public KetQuaTiepNhanHangLoat importExcel(long maNamHoc, MultipartFile file, String tenDangNhap) {
        kiemTraDieuKien(maNamHoc, tenDangNhap);
        var ketQua = new ArrayList<ChiTiet>();
        for (var dong : excel.docFile(file)) {
            if (dong.loi() != null) {
                ketQua.add(new ChiTiet(dong.soDong(), null, dong.maNghiepVu(), TrangThai.ERROR, dong.loi()));
                continue;
            }
            ketQua.add(xuLyDong(dong.soDong(), null, dong.maNghiepVu(),
                    () -> tiepNhan.tiepNhan(maNamHoc, dong.request(), tenDangNhap)));
        }
        return KetQuaTiepNhanHangLoat.tongHop(ketQua);
    }

    // Mỗi lần gọi service qua Spring proxy có transaction riêng. Chỉ lỗi dữ liệu được xử lý theo dòng.
    private ChiTiet xuLyDong(int dong, Long id, String ma, Supplier<TiepNhanHocSinhResponse> thaoTac) {
        try {
            var hs = thaoTac.get();
            return new ChiTiet(dong, hs.maHocSinh(), hs.maNghiepVu(),
                    hs.moiTiepNhan() ? TrangThai.SUCCESS : TrangThai.ALREADY_EXISTS,
                    hs.moiTiepNhan() ? "Tiếp nhận thành công" : "Học sinh đã được tiếp nhận");
        } catch (LoiNamHoc ex) {
            if (ex.getStatus().value() == 403 || "SCHOOL_YEAR_NOT_FOUND".equals(ex.getCode())) {
                throw ex;
            }
            return new ChiTiet(dong, id, ma, TrangThai.ERROR, ex.getMessage());
        }
    }

    private void kiemTraDieuKien(long maNamHoc, String tenDangNhap) {
        kiemTraGiaoVu(tenDangNhap);
        if (!dao.tonTaiNamHoc(maNamHoc)) {
            throw new LoiNamHoc(404, "SCHOOL_YEAR_NOT_FOUND", "maNamHoc", "Không tìm thấy năm học");
        }
        namHocWriteGuard.kiemTraNamHoc(maNamHoc);
    }

    private void kiemTraGiaoVu(String tenDangNhap) {
        if (dao.timMaTaiKhoanGiaoVu(tenDangNhap).isEmpty()) {
            throw new LoiNamHoc(403, "FORBIDDEN", "taiKhoan", "Cần tài khoản giáo vụ đang hoạt động");
        }
    }
}
