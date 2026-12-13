package com.example.highschool_management.dto.response;

import com.example.highschool_management.enums.TrangThaiHocMon;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class HocSinhSoDiemResponse {
    @JsonProperty("ma_ho_so_hoc_sinh_theo_nam")
    private Long maHoSoHocSinhTheoNam;

    @JsonProperty("ma_hoc_sinh")
    private Long maHocSinh;

    @JsonProperty("ma_nghiep_vu_hoc_sinh")
    private String maNghiepVuHocSinh;

    @JsonProperty("ho_ten")
    private String hoTen;

    @JsonProperty("trang_thai_hoc_mon")
    private TrangThaiHocMon trangThaiHocMon;

    @JsonProperty("can_cu")
    private String canCu;

    @JsonProperty("danh_sach_diem")
    private List<DiemHocSinhResponse> danhSachDiem;
}
