package com.example.highschool_management.model;

import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;

@Getter
@Setter
public class LichSuXepLop {
    private Integer ma_dinh_danh;

    private Integer phien_ban;

    private Integer ma_ho_so_hoc_sinh_theo_nam;

    private Integer ma_lop;

    private LocalDate ngay_bat_dau;

    private LocalDate ngay_ket_thuc;

    private String ly_do;

}
