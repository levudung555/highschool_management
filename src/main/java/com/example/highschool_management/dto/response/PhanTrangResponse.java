package com.example.highschool_management.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import lombok.Builder;
import lombok.Data;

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
