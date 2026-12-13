package com.example.highschool_management.mapper;

import com.example.highschool_management.dao.KhoaDuLieuDao;
import com.example.highschool_management.dto.response.KhoaCotDiemResponse;
import com.example.highschool_management.dto.response.KhoaDuLieuResponse;
import com.example.highschool_management.dto.response.KhoaRenLuyenResponse;
import com.example.highschool_management.dto.response.MonHocKhoaCotDiemResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class KhoaDuLieuMapper {
    public KhoaDuLieuResponse toResponse(
            KhoaDuLieuDao.ThongTinLopHocKy info,
            List<KhoaDuLieuDao.CotDiemKhoaData> cotDiem,
            KhoaDuLieuDao.TrangThaiKhoaRenLuyenData renLuyen) {
        Map<Long, List<KhoaCotDiemResponse>> theoMon = new LinkedHashMap<>();
        Map<Long, String> tenMon = new LinkedHashMap<>();

        for (KhoaDuLieuDao.CotDiemKhoaData row : cotDiem) {
            tenMon.putIfAbsent(row.maMonHoc(), row.tenMonHoc());
            theoMon.computeIfAbsent(row.maMonHoc(), ignored -> new ArrayList<>())
                    .add(toCotDiem(row));
        }

        List<MonHocKhoaCotDiemResponse> monHoc =
                theoMon.entrySet().stream()
                        .map(
                                entry ->
                                        MonHocKhoaCotDiemResponse.builder()
                                                .maMonHoc(entry.getKey())
                                                .tenMonHoc(tenMon.get(entry.getKey()))
                                                .danhSachCotDiem(entry.getValue())
                                                .build())
                        .toList();

        return KhoaDuLieuResponse.builder()
                .maNamHoc(info.maNamHoc())
                .namHoc(info.maNghiepVuNamHoc())
                .maHocKy(info.maHocKy())
                .soThuTuHocKy(info.soThuTuHocKy())
                .maLop(info.maLop())
                .tenLop(info.tenLop())
                .danhSachMonHoc(monHoc)
                .khoaRenLuyen(toRenLuyen(info.maLop(), info.maHocKy(), renLuyen))
                .build();
    }

    public KhoaCotDiemResponse toCotDiem(KhoaDuLieuDao.CotDiemKhoaData row) {
        return KhoaCotDiemResponse.builder()
                .maCotDiemApDungChoLop(row.maCotDiemApDungChoLop())
                .maCotDiem(row.maCotDiem())
                .maNghiepVu(row.maNghiepVu())
                .loai(row.loai())
                .dangKhoa(Boolean.TRUE.equals(row.dangKhoa()))
                .phienBan(row.phienBan() == null ? 0 : row.phienBan())
                .build();
    }

    public KhoaRenLuyenResponse toRenLuyen(
            long maLop, long maHocKy, KhoaDuLieuDao.TrangThaiKhoaRenLuyenData state) {
        return KhoaRenLuyenResponse.builder()
                .maLop(maLop)
                .maHocKy(maHocKy)
                .khoaNhanXet(state != null && Boolean.TRUE.equals(state.khoaNhanXet()))
                .khoaMucRenLuyen(state != null && Boolean.TRUE.equals(state.khoaMucRenLuyen()))
                .phienBan(state == null || state.phienBan() == null ? 0 : state.phienBan())
                .build();
    }
}
