package com.example.highschool_management.mapper;

import com.example.highschool_management.dto.response.DanhSachDotNhapDiemResponse;
import com.example.highschool_management.dto.response.DotNhapDiemResponse;
import com.example.highschool_management.enums.TrangThaiDotNhapDiem;
import com.example.highschool_management.model.DotNhapDiem;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DotNhapDiemMapper {
    public DotNhapDiemResponse toResponse(DotNhapDiem d, List<Long> cotDiem, TrangThaiDotNhapDiem trangThai) {
        return new DotNhapDiemResponse((long)d.getMa_dinh_danh(), d.getPhien_ban(), (long)d.getMa_hoc_ky(),
                d.getTen(), d.getNgay_bat_dau(), d.getNgay_ket_thuc(), d.getDang_khoa(),
                d.getCho_phep_nhap_sau_han(), trangThai, cotDiem);
    }

    public DanhSachDotNhapDiemResponse toDanhSach(DotNhapDiem d, Integer soLuong, TrangThaiDotNhapDiem trangThai) {
        return DanhSachDotNhapDiemResponse.builder().maDinhDanh((long)d.getMa_dinh_danh())
                .phienBan(d.getPhien_ban()).maHocKy((long)d.getMa_hoc_ky()).ten(d.getTen())
                .ngayBatDau(d.getNgay_bat_dau()).ngayKetThuc(d.getNgay_ket_thuc())
                .dangKhoa(d.getDang_khoa()).choPhepNhapSauHan(d.getCho_phep_nhap_sau_han())
                .trangThai(trangThai).soLuongCotDiem(soLuong).build();
    }
}
