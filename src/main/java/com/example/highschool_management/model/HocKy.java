package com.example.highschool_management.model;

import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;

@Getter
@Setter
public class HocKy {
    private Integer ma_dinh_danh;

    private Integer phien_ban;

    private Integer ma_nam_hoc;

    private Integer so_thu_tu_hoc_ky;

    private LocalDate ngay_bat_dau;

    private LocalDate ngay_ket_thuc;

}
