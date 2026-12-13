package com.example.highschool_management.dao;

import com.example.highschool_management.dto.request.LocDotNhapDiemRequest;
import com.example.highschool_management.dto.response.CotDiemResponse;
import com.example.highschool_management.enums.LoaiCotDiem;
import com.example.highschool_management.model.DotNhapDiem;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DotNhapDiemDao {
    boolean hocKyTonTai(long maHocKy);

    boolean tenDaTonTai(long maHocKy, String ten, Long boQuaId);

    DotNhapDiem tao(DotNhapDiem dotNhapDiem);

    Optional<DotNhapDiem> timTheoId(long id, boolean khoaDong);

    boolean capNhatNeuDungPhienBan(DotNhapDiem dotNhapDiem, int phienBanCu);

    List<Long> layIdCotDiem(long maDotNhapDiem);

    List<Long> layIdCotDiemTheoDanhSach(List<Long> ids);

    List<Long> layIdCotDiemKhongThuocHocKy(List<Long> ids, long maHocKy);

    void themCotDiem(long maDotNhapDiem, List<Long> maCotDiem);

    void xoaCotDiemKhongNamTrongDanhSach(long maDotNhapDiem, List<Long> maCotDiem);

    long demDotNhapDiem(LocDotNhapDiemRequest boLoc, LocalDate homNay);

    List<DotNhapDiem> timDanhSach(LocDotNhapDiemRequest boLoc, LocalDate homNay, int offset);

    List<Integer> demCotDiemTheoDot(List<Long> maDotNhapDiem);

    Optional<DotNhapDiemChiTietData> timChiTiet(long id);

    boolean cotDiemTonTai(long maCotDiem);

    boolean cotDiemCungHocKy(long maCotDiem, long maHocKy);

    boolean cotDiemThuocDot(long maDotNhapDiem, long maCotDiem);

    List<Long> layCotDiemKhongThuocDot(long maDotNhapDiem, List<Long> maCotDiem);

    List<CotDiemResponse> layDanhSachCotDiem(long maHocKy, LoaiCotDiem loai);

    record DotNhapDiemChiTietData(
            DotNhapDiem dotNhapDiem,
            Long maNamHoc,
            String namHoc,
            Integer soThuTuHocKy,
            List<com.example.highschool_management.mapper.DotNhapDiemMapper.CotDiemMonHocRow>
                    cotDiemRows) {}
}
