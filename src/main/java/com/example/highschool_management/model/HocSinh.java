package com.example.highschool_management.model;

import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;

@Getter
@Setter
public class HocSinh {
    private Integer ma_dinh_danh;

    private Integer phien_ban;

    private String ma_nghiep_vu;

    private String ho_ten;

    private LocalDate ngay_sinh;

    private String thong_tin_lien_he;

}
