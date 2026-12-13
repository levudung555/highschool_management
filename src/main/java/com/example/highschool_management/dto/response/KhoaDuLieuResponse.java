package com.example.highschool_management.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class KhoaDuLieuResponse {
    @JsonProperty("ma_nam_hoc")
    private Long maNamHoc;

    @JsonProperty("nam_hoc")
    private String namHoc;

    @JsonProperty("ma_hoc_ky")
    private Long maHocKy;

    @JsonProperty("so_thu_tu_hoc_ky")
    private Integer soThuTuHocKy;

    @JsonProperty("ma_lop")
    private Long maLop;

    @JsonProperty("ten_lop")
    private String tenLop;

    @JsonProperty("danh_sach_mon_hoc")
    private List<MonHocKhoaCotDiemResponse> danhSachMonHoc;

    @JsonProperty("khoa_ren_luyen")
    private KhoaRenLuyenResponse khoaRenLuyen;
}
