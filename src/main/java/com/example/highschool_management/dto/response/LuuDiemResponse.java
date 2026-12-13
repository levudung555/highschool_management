package com.example.highschool_management.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class LuuDiemResponse {
    @JsonProperty("ma_mon_lop_hoc_ky")
    private Long maMonLopHocKy;

    @JsonProperty("ma_dot_nhap_diem")
    private Long maDotNhapDiem;

    @JsonProperty("so_luong_yeu_cau")
    private Integer soLuongYeuCau;

    @JsonProperty("so_luong_tao_moi")
    private Integer soLuongTaoMoi;

    @JsonProperty("so_luong_cap_nhat")
    private Integer soLuongCapNhat;

    @JsonProperty("so_luong_khong_thay_doi")
    private Integer soLuongKhongThayDoi;

    @JsonProperty("danh_sach_diem")
    private List<DiemHocSinhResponse> danhSachDiem;
}
