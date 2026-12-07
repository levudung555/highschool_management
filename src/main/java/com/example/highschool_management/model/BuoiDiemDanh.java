package com.example.highschool_management.model;

import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;

@Getter
@Setter
public class BuoiDiemDanh {
    private Integer ma_dinh_danh;

    private Integer phien_ban;

    private Integer ma_lop;

    private LocalDate ngay_diem_danh;

    private String buoi_hoc;

    private Boolean tinh_vao_chuyen_can_ca_nam;

}
