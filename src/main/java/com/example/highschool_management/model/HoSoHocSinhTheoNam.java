package com.example.highschool_management.model;

import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Getter
@Setter
public class HoSoHocSinhTheoNam {
    private Integer ma_dinh_danh;

    private Integer phien_ban;

    private Integer ma_hoc_sinh;

    private Integer ma_nam_hoc;

    private String nguon_tiep_nhan;

    private String tham_chieu_ho_so_nguon;

    private String trang_thai;

    private BigDecimal diem_tuyen_sinh;

}
