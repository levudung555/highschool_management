package com.example.highschool_management.mapper;

import com.example.highschool_management.dao.SoDiemDao;
import com.example.highschool_management.dto.response.*;
import com.example.highschool_management.enums.*;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class SoDiemMapper {
    public CotDiemSoDiemResponse toCot(
            SoDiemDao.Cot c, boolean thuocDot, boolean edit, String reason) {
        return CotDiemSoDiemResponse.builder()
                .maCotDiem(c.maCotDiem())
                .maCotDiemApDungChoLop(c.maCotDiemApDungChoLop())
                .maNghiepVu(c.maNghiepVu())
                .loai(LoaiCotDiem.valueOf(c.loai()))
                .dangKhoa(c.dangKhoa())
                .thuocDotNhapDiem(thuocDot)
                .duocPhepSua(edit)
                .lyDoKhongDuocSua(reason)
                .build();
    }

    public DiemHocSinhResponse toDiem(
            SoDiemDao.Diem d,
            long maHoSo,
            long maCot,
            Long maMl,
            Long maDot,
            boolean editable,
            String reason) {
        return DiemHocSinhResponse.builder()
                .maDinhDanh(d == null ? null : d.maDinhDanh())
                .maHoSoHocSinhTheoNam(maHoSo)
                .maCotDiem(maCot)
                .maMonLopHocKy(d == null ? null : d.maMonLopHocKy())
                .maDotNhapDiem(d == null ? null : d.maDotNhapDiem())
                .diemSo(
                        d == null || d.diemSoNhan10() == null
                                ? null
                                : BigDecimal.valueOf(d.diemSoNhan10(), 1))
                .ketQuaDatHoacChuaDat(
                        d == null || d.ketQua() == null
                                ? null
                                : KetQuaDanhGiaMonHoc.valueOf(d.ketQua()))
                .ghiChu(d == null ? null : d.ghiChu())
                .phienBan(d == null ? 0 : d.phienBan())
                .duocPhepSua(editable)
                .lyDoKhongDuocSua(reason)
                .build();
    }

    public PhanCongNhapDiemResponse toPhanCong(SoDiemDao.PhamVi p, List<LoaiCotDiem> types) {
        return PhanCongNhapDiemResponse.builder()
                .maMonLopHocKy(p.maMonLopHocKy())
                .maHocKy(p.maHocKy())
                .maLop(p.maLop())
                .tenLop(p.tenLop())
                .maMonHoc(p.maMonHoc())
                .tenMonHoc(p.tenMonHoc())
                .hinhThucDanhGia(HinhThucDanhGia.valueOf(p.hinhThucDanhGia()))
                .danhSachLoaiDiemDuocNhap(types)
                .build();
    }

    public DotNhapDiemPhuHopResponse toDot(
            SoDiemDao.Dot d, TrangThaiDotNhapDiem state, List<Long> columns) {
        return DotNhapDiemPhuHopResponse.builder()
                .maDinhDanh(d.maDinhDanh())
                .ten(d.ten())
                .ngayBatDau(d.ngayBatDau())
                .ngayKetThuc(d.ngayKetThuc())
                .choPhepNhapSauHan(d.choPhepNhapSauHan())
                .trangThai(state)
                .danhSachCotDiemDuocNhap(columns)
                .build();
    }
}
