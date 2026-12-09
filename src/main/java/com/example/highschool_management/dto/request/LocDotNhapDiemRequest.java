package com.example.highschool_management.dto.request;

import com.example.highschool_management.enums.TrangThaiDotNhapDiem;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class LocDotNhapDiemRequest {

    @jakarta.validation.constraints.Positive
    @com.fasterxml.jackson.annotation.JsonProperty("ma_hoc_ky")
    private Long maHocKy;

    @Size(max = 200)
    @com.fasterxml.jackson.annotation.JsonProperty("tu_khoa")
    private String tuKhoa;

    @com.fasterxml.jackson.annotation.JsonProperty("trang_thai")
    private TrangThaiDotNhapDiem trangThai;

    @Min(0)
    @com.fasterxml.jackson.annotation.JsonProperty("trang")
    private Integer trang = 0;

    @Min(1)
    @Max(100)
    @com.fasterxml.jackson.annotation.JsonProperty("kich_thuoc")
    private Integer kichThuoc=10;


}
