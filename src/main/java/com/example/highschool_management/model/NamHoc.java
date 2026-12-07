package com.example.highschool_management.model;

import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;

@Getter
@Setter
public class NamHoc {
    private Integer ma_dinh_danh;

    private Integer phien_ban;

    private String ma_nghiep_vu;

    private LocalDate ngay_bat_dau;

    private LocalDate ngay_ket_thuc;

}
