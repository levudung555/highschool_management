package com.example.highschool_management.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonProperty;


@Data
@Builder
public class MonHocCotDiemResponse {

    @JsonProperty("ma_mon_hoc")
    private Long maMonHoc;

    @JsonProperty("ten_mon_hoc")
    private String tenMonHoc;

    @JsonProperty("danh_sach_cot_diem")
    private List<CotDiemResponse> danhSachCotDiem;
}
