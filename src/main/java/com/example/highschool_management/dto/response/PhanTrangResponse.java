package com.example.highschool_management.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@Builder
public class PhanTrangResponse<T> {
    @JsonProperty("items")
    private List<T> items;

    @JsonProperty("trang")
    private Integer trang;

    @JsonProperty("kich_thuoc")
    private Integer kichThuoc;

    @JsonProperty("tong_so_ban_ghi")
    private Long tongSoBanGhi;

    @JsonProperty("tong_so_trang")
    private Integer tongSoTrang;
}
