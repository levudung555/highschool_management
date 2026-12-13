package com.example.highschool_management.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CapNhatKhoaCotDiemResponse {
    @JsonProperty("ma_lop")
    private Long maLop;

    @JsonProperty("ma_hoc_ky")
    private Long maHocKy;

    @JsonProperty("so_luong_yeu_cau")
    private Integer soLuongYeuCau;

    @JsonProperty("so_luong_cap_nhat")
    private Integer soLuongCapNhat;

    @JsonProperty("so_luong_khong_thay_doi")
    private Integer soLuongKhongThayDoi;

    @JsonProperty("danh_sach_cot_diem")
    private List<KhoaCotDiemResponse> danhSachCotDiem;
}
