package com.example.highschool_management.dto.response;

import com.example.highschool_management.enums.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.List;

public final class TongHopResponses {
    private TongHopResponses() {}

    public record Loi(
            @JsonProperty("ma_ho_so_hoc_sinh_theo_nam") Long maHoSo,
            @JsonProperty("ma_mon_hoc") Long maMon,
            @JsonProperty("ma_cot_diem") Long maCot,
            @JsonProperty("ma_hoc_ky") Long maHocKy,
            @JsonProperty("ma_loi") String maLoi,
            @JsonProperty("noi_dung") String noiDung) {}

    public record Mon(
            @JsonProperty("ma_mon_hoc") Long maMon,
            @JsonProperty("ten_mon_hoc") String tenMon,
            @JsonProperty("hinh_thuc_danh_gia") String hinhThuc,
            @JsonProperty("trang_thai_hoc_mon") String trangThai,
            @JsonProperty("diem_trung_binh_hk1") BigDecimal diemHk1,
            @JsonProperty("diem_trung_binh_hk2") BigDecimal diemHk2,
            @JsonProperty("diem_trung_binh_ca_nam") BigDecimal diemCaNam,
            @JsonProperty("ket_qua_hk1") String ketQuaHk1,
            @JsonProperty("ket_qua_hk2") String ketQuaHk2,
            @JsonProperty("ket_qua_ca_nam") String ketQuaCaNam,
            @JsonProperty("diem_sau_danh_gia_lai") BigDecimal diemSauDanhGiaLai,
            @JsonProperty("ket_qua_sau_danh_gia_lai") String ketQuaSauDanhGiaLai,
            @JsonProperty("du_du_lieu") Boolean duDuLieu,
            @JsonProperty("danh_sach_du_lieu_thieu") List<String> thieu) {}

    public record HocSinh(
            @JsonProperty("ma_ho_so_hoc_sinh_theo_nam") Long maHoSo,
            @JsonProperty("ma_hoc_sinh") Long maHocSinh,
            @JsonProperty("ma_nghiep_vu_hoc_sinh") String maNghiepVu,
            @JsonProperty("ho_ten") String hoTen,
            @JsonProperty("danh_sach_mon_hoc") List<Mon> monHoc,
            @JsonProperty("muc_hoc_tap_ban_dau") MucKetQuaHocTap mucHocTapBanDau,
            @JsonProperty("muc_hoc_tap") MucKetQuaHocTap mucHocTap,
            @JsonProperty("muc_ren_luyen") MucRenLuyen mucRenLuyen,
            @JsonProperty("so_buoi_nghi_co_phep") Integer nghiCoPhep,
            @JsonProperty("so_buoi_nghi_khong_phep") Integer nghiKhongPhep,
            @JsonProperty("tong_so_buoi_nghi") Integer tongNghi,
            @JsonProperty("quyet_dinh_cuoi_nam") QuyetDinhCuoiNam quyetDinh,
            @JsonProperty("du_du_lieu") Boolean duDuLieu,
            @JsonProperty("ly_do_dieu_chinh_muc_hoc_tap") String lyDoDieuChinh,
            @JsonProperty("danh_sach_loi") List<Loi> loi) {}

    public record XemTruoc(
            @JsonProperty("ma_lop") Long maLop,
            @JsonProperty("ten_lop") String tenLop,
            @JsonProperty("ma_nam_hoc") Long maNamHoc,
            @JsonProperty("nam_hoc") String namHoc,
            @JsonProperty("giai_doan_tong_hop") GiaiDoanTongHop giaiDoan,
            @JsonProperty("tong_so_hoc_sinh") Integer tongHocSinh,
            @JsonProperty("so_hoc_sinh_du_du_lieu") Integer duDuLieu,
            @JsonProperty("so_hoc_sinh_thieu_du_lieu") Integer thieuDuLieu,
            @JsonProperty("duoc_phep_chot") Boolean duocChot,
            @JsonProperty("preview_token") String previewToken,
            @JsonProperty("danh_sach_hoc_sinh") List<HocSinh> hocSinh) {}

    public record KetQuaChot(
            @JsonProperty("ma_dinh_danh") Long id,
            @JsonProperty("ma_ho_so_hoc_sinh_theo_nam") Long maHoSo,
            @JsonProperty("lan_tong_hop") Integer lanTongHop,
            @JsonProperty("phien_ban") Integer phienBan,
            @JsonProperty("trang_thai") TrangThaiTongHop trangThai,
            @JsonProperty("quyet_dinh_cuoi_nam") QuyetDinhCuoiNam quyetDinh) {}

    public record Chot(
            @JsonProperty("ma_lop") Long maLop,
            @JsonProperty("giai_doan_tong_hop") GiaiDoanTongHop giaiDoan,
            @JsonProperty("so_luong_da_chot") Integer soLuong,
            @JsonProperty("danh_sach_ket_qua") List<KetQuaChot> ketQua) {}

    public record DanhGiaLai(
            @JsonProperty("ma_dinh_danh") Long id,
            @JsonProperty("ma_ho_so_hoc_sinh_theo_nam") Long maHoSo,
            @JsonProperty("ma_mon_hoc") Long maMon,
            @JsonProperty("loai") LoaiDanhGiaLai loai,
            @JsonProperty("gia_tri_danh_gia") String giaTri,
            @JsonProperty("can_cu") String canCu,
            @JsonProperty("ma_tai_khoan_nguoi_duyet") Long maTaiKhoan,
            @JsonProperty("phien_ban") Integer phienBan) {}
}
