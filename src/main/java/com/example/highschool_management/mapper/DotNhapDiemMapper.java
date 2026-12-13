package com.example.highschool_management.mapper;

import com.example.highschool_management.dto.response.ChiTietDotNhapDiemResponse;
import com.example.highschool_management.dto.response.CotDiemResponse;
import com.example.highschool_management.dto.response.DanhSachDotNhapDiemResponse;
import com.example.highschool_management.dto.response.DotNhapDiemResponse;
import com.example.highschool_management.dto.response.MonHocCotDiemResponse;
import com.example.highschool_management.enums.TrangThaiDotNhapDiem;
import com.example.highschool_management.model.DotNhapDiem;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class DotNhapDiemMapper {
    public DotNhapDiemResponse toResponse(
            DotNhapDiem dotNhapDiem, List<Long> cotDiem, TrangThaiDotNhapDiem trangThai) {
        return new DotNhapDiemResponse(
                (long) dotNhapDiem.getMa_dinh_danh(),
                dotNhapDiem.getPhien_ban(),
                (long) dotNhapDiem.getMa_hoc_ky(),
                dotNhapDiem.getTen(),
                dotNhapDiem.getNgay_bat_dau(),
                dotNhapDiem.getNgay_ket_thuc(),
                dotNhapDiem.getDang_khoa(),
                dotNhapDiem.getCho_phep_nhap_sau_han(),
                trangThai,
                cotDiem);
    }

    public DanhSachDotNhapDiemResponse toDanhSach(
            DotNhapDiem dotNhapDiem, Integer soLuongCotDiem, TrangThaiDotNhapDiem trangThai) {
        return DanhSachDotNhapDiemResponse.builder()
                .maDinhDanh((long) dotNhapDiem.getMa_dinh_danh())
                .phienBan(dotNhapDiem.getPhien_ban())
                .maHocKy((long) dotNhapDiem.getMa_hoc_ky())
                .ten(dotNhapDiem.getTen())
                .ngayBatDau(dotNhapDiem.getNgay_bat_dau())
                .ngayKetThuc(dotNhapDiem.getNgay_ket_thuc())
                .dangKhoa(dotNhapDiem.getDang_khoa())
                .choPhepNhapSauHan(dotNhapDiem.getCho_phep_nhap_sau_han())
                .trangThai(trangThai)
                .soLuongCotDiem(soLuongCotDiem)
                .build();
    }

    public ChiTietDotNhapDiemResponse toChiTiet(
            DotNhapDiem dotNhapDiem,
            Long maNamHoc,
            String namHoc,
            Integer soThuTuHocKy,
            List<CotDiemMonHocRow> cotDiemRows) {
        Map<Long, List<CotDiemResponse>> cotDiemTheoMon = new LinkedHashMap<>();
        Map<Long, String> tenMonHocTheoId = new LinkedHashMap<>();

        for (CotDiemMonHocRow row : cotDiemRows) {
            tenMonHocTheoId.putIfAbsent(row.maMonHoc(), row.tenMonHoc());
            List<CotDiemResponse> cotDiemMonHoc =
                    cotDiemTheoMon.computeIfAbsent(row.maMonHoc(), ignored -> new ArrayList<>());

            if (row.maCotDiem() != null) {
                cotDiemMonHoc.add(
                        CotDiemResponse.builder()
                                .maDinhDanh(row.maCotDiem())
                                .maNghiepVu(row.maNghiepVuCotDiem())
                                .loai(row.loaiCotDiem())
                                .build());
            }
        }

        List<MonHocCotDiemResponse> danhSachMonHoc =
                cotDiemTheoMon.entrySet().stream()
                        .map(
                                entry ->
                                        MonHocCotDiemResponse.builder()
                                                .maMonHoc(entry.getKey())
                                                .tenMonHoc(tenMonHocTheoId.get(entry.getKey()))
                                                .danhSachCotDiem(entry.getValue())
                                                .build())
                        .toList();

        return ChiTietDotNhapDiemResponse.builder()
                .maDinhDanh((long) dotNhapDiem.getMa_dinh_danh())
                .phienBan(dotNhapDiem.getPhien_ban())
                .maNamHoc(maNamHoc)
                .namHoc(namHoc)
                .maHocKy((long) dotNhapDiem.getMa_hoc_ky())
                .soThuTuHocKy(soThuTuHocKy)
                .ten(dotNhapDiem.getTen())
                .ngayBatDau(dotNhapDiem.getNgay_bat_dau())
                .ngayKetThuc(dotNhapDiem.getNgay_ket_thuc())
                .dangKhoa(dotNhapDiem.getDang_khoa())
                .choPhepNhapSauHan(dotNhapDiem.getCho_phep_nhap_sau_han())
                .danhSachMonHoc(danhSachMonHoc)
                .build();
    }

    public record CotDiemMonHocRow(
            Long maMonHoc,
            String tenMonHoc,
            Long maCotDiem,
            String maNghiepVuCotDiem,
            com.example.highschool_management.enums.LoaiCotDiem loaiCotDiem) {}
}
