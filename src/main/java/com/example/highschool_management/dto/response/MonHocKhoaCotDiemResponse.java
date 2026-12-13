package com.example.highschool_management.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MonHocKhoaCotDiemResponse {
    @JsonProperty("ma_mon_hoc")
    private Long maMonHoc;

    @JsonProperty("ten_mon_hoc")
    private String tenMonHoc;

    @JsonProperty("danh_sach_cot_diem")
    private List<KhoaCotDiemResponse> danhSachCotDiem;
}
