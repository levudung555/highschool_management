package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.TiepNhanHocSinhDao;
import com.example.highschool_management.dto.request.TiepNhanHocSinhRequest;
import com.example.highschool_management.dto.response.HocSinhChuaPhanLopResponse;
import com.example.highschool_management.dto.response.HocSinhTraCuuResponse;
import com.example.highschool_management.dto.response.TiepNhanHocSinhResponse;
import com.example.highschool_management.exception.LoiNamHoc;
import com.example.highschool_management.service.TiepNhanHocSinhService;
import com.example.highschool_management.service.NamHocWriteGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('OFFICE')")
public class TiepNhanHocSinhServiceImpl implements TiepNhanHocSinhService {
    private final TiepNhanHocSinhDao tiepNhanHocSinhDao;
    private final NamHocWriteGuard namHocWriteGuard;

    @Override
    @Transactional(readOnly = true)
    public List<HocSinhTraCuuResponse> layDanhSachNguon(
            long maNamHoc, String tuKhoa, int page, int size, String tenDangNhap
    ) {
        layMaGiaoVu(tenDangNhap);
        kiemTraNamHoc(maNamHoc);
        if (page < 0) {
            throw new LoiNamHoc(422, "INVALID_PAGE", "page", "Số trang phải từ 0 trở lên");
        }
        if (size < 1 || size > 100) {
            throw new LoiNamHoc(422, "INVALID_SIZE", "size", "Mỗi trang có từ 1 đến 100 học sinh");
        }
        return tiepNhanHocSinhDao.layDanhSachNguon(maNamHoc, tuKhoa.strip(), size, (long) page * size);
    }

    @Override
    @Transactional
    public TiepNhanHocSinhResponse tiepNhanTheoId(long maNamHoc, long maHocSinh, BigDecimal diem, String tenDangNhap) {
        long maTaiKhoan = layMaGiaoVu(tenDangNhap);
        kiemTraNamHoc(maNamHoc);
        namHocWriteGuard.kiemTraNamHoc(maNamHoc);
        var hs = tiepNhanHocSinhDao.khoaHocSinhTheoId(maHocSinh)
                .orElseThrow(() -> new LoiNamHoc(404, "STUDENT_NOT_FOUND", "maHocSinh",
                        "Không tìm thấy học sinh có ID " + maHocSinh));
        return luuHoSoNam(maNamHoc, hs, null, diem, maTaiKhoan);
    }
    @Override
    @Transactional
    public TiepNhanHocSinhResponse tiepNhan(
            long maNamHoc, TiepNhanHocSinhRequest request, String tenDangNhap){
        long maTaiKhoan = layMaGiaoVu(tenDangNhap);
        kiemTraNamHoc(maNamHoc);
        namHocWriteGuard.kiemTraNamHoc(maNamHoc);

        String ma = kiemTraMaNghiepVu(request.maNghiepVu());
        String hoTen = chuanHoaHoTen(request.hoTen());
        String thamChieu = chuanHoaThamChieu(request.thamChieuHoSoNguon());
        var hocSinh = tiepNhanHocSinhDao.layHoacTaoHocSinh(ma, hoTen, request.ngaySinh());
        if(!chuanHoaHoTen(hocSinh.hoTen()).equalsIgnoreCase(hoTen)){
            throw new LoiNamHoc(
                    422, "INVALID_STUDENT_NAME", "hoTen",
                    "Họ tên học sinh không trùng với hồ sơ đã có."
            );
        }
        if (!hocSinh.ngaySinh().equals(request.ngaySinh())) {
            throw new LoiNamHoc(
                    409, "STUDENT_IDENTITY_CONFLICT", "ngaySinh",
                    "Mã học sinh đã tồn tại với ngày sinh khác. Vui lòng đối chiếu hồ sơ."
            );
        }
        return luuHoSoNam(maNamHoc, hocSinh, thamChieu, request.diemTuyenSinh(), maTaiKhoan);
    }

    private TiepNhanHocSinhResponse luuHoSoNam(
            long maNamHoc, HocSinhTraCuuResponse hocSinh, String thamChieu, BigDecimal diem, long maTaiKhoan
    ) {
        long maHocSinh = hocSinh.maDinhDanh();
        var hoSoHienCo = tiepNhanHocSinhDao.timHoSoNamDeTiepNhan(maHocSinh, maNamHoc);
        if(hoSoHienCo.isPresent()){
            var cu = hoSoHienCo.get();
            if(!"INTAKE".equals(cu.nguonTiepNhan())){
                throw new LoiNamHoc(
                        409, "STUDENT_ALREADY_ENROLLED", "maNghiepVu",
                        "Học sinh đã được tiếp nhận vào năm học này."
                );
            }
            String thamChieuCu = chuanHoaThamChieu(
                    cu.thamChieuHoSoNguon()
            );
            if (thamChieu != null
                    && !thamChieu.equalsIgnoreCase(thamChieuCu)) {

                throw new LoiNamHoc(
                        409,
                        "STUDENT_REFERENCE_CONFLICT",
                        "thamChieuHoSoNguon",
                        "Học sinh đã được tiếp nhận với hồ sơ nguồn khác."
                );
            }
            if (diem != null && (cu.diemTuyenSinh() == null || diem.compareTo(cu.diemTuyenSinh()) != 0)) {
                throw new LoiNamHoc(409, "SCORE_CONFLICT", "diemTuyenSinh",
                        "Hồ sơ đã có. Hãy cập nhật điểm ở danh sách chờ phân lớp.");
            }
            return new TiepNhanHocSinhResponse(cu.maHoSoTheoNam(), maHocSinh, maNamHoc, false, hocSinh.maNghiepVu());
        }
        long maHoSo = tiepNhanHocSinhDao.themHoSoNam(maHocSinh, maNamHoc, thamChieu, diem);
        tiepNhanHocSinhDao.ghiNhatKyTiepNhan(maTaiKhoan, maHoSo, maHocSinh, maNamHoc);
        return new TiepNhanHocSinhResponse(maHoSo, maHocSinh, maNamHoc, true, hocSinh.maNghiepVu());
    }
    @Override
    @Transactional(readOnly = true)
    public List<HocSinhChuaPhanLopResponse> layDanhSachChuaPhanLop(
            long maNamHoc, String tenDangNhap
    ) {
        layMaGiaoVu(tenDangNhap);
        kiemTraNamHoc(maNamHoc);
        return tiepNhanHocSinhDao.layDanhSachChuaPhanLop(maNamHoc);
    }

    private long layMaGiaoVu(String tenDangNhap){
        return tiepNhanHocSinhDao.timMaTaiKhoanGiaoVu(tenDangNhap)
                .orElseThrow(() -> new LoiNamHoc(
                        403, "FORBIDDEN", "taiKhoan",
                        "Cần tài khoản giáo vụ đang hoạt động."
                ));
    }
    private void kiemTraNamHoc(long maNamHoc){
        if(!tiepNhanHocSinhDao.tonTaiNamHoc(maNamHoc)){
            throw new LoiNamHoc(
                    404, "SCHOOL_YEAR_NOT_FOUND", "maNamHoc",
                    "Không tìm thấy năm học"
            );
        }
    }
    private String kiemTraMaNghiepVu(String giaTri) {
        if (giaTri == null || giaTri.isBlank() || giaTri.strip().length() > 255) {
            throw new LoiNamHoc(
                    422, "INVALID_STUDENT_CODE", "maNghiepVu",
                    "Vui lòng nhập mã học sinh từ 1 đến 255 ký tự."
            );
        }
        return giaTri.strip();
    }
    private String chuanHoaHoTen(String giaTri) {
        return giaTri.strip().replaceAll("(?U)\\s+", " ");
    }
    private String chuanHoaThamChieu(String giaTri) {
        return giaTri == null || giaTri.isBlank() ? null : giaTri.strip();
    }
}
