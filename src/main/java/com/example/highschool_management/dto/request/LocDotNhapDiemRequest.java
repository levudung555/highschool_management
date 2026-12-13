package com.example.highschool_management.dto.request;

import com.example.highschool_management.enums.TrangThaiDotNhapDiem;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.web.bind.annotation.BindParam;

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
    private Integer kichThuoc = 10;

    public LocDotNhapDiemRequest(
            @BindParam("ma_hoc_ky") Long maHocKy,
            @BindParam("tu_khoa") String tuKhoa,
            @BindParam("trang_thai") TrangThaiDotNhapDiem trangThai,
            Integer trang,
            @BindParam("kich_thuoc") Integer kichThuoc) {
        this.maHocKy = maHocKy;
        this.tuKhoa = tuKhoa;
        this.trangThai = trangThai;
        if (trang != null) {
            this.trang = trang;
        }
        if (kichThuoc != null) {
            this.kichThuoc = kichThuoc;
        }
    }
}
