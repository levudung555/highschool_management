package com.example.highschool_management.model;

import lombok.*;

@Getter
@Setter
@Builder @NoArgsConstructor @AllArgsConstructor
public class TaiKhoan {
    private Integer maDinhDanh;

    private Integer phienBan;

    private Integer maCanBo;

    private String tenDangNhap;

    private String matKhauDaBam;

    private String vaiTro;

    private Boolean dangHoatDong;


}
