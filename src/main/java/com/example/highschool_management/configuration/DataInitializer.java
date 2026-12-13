package com.example.highschool_management.configuration;

import com.example.highschool_management.dao.CanBoDao;
import com.example.highschool_management.dao.TaiKhoanDao;
import com.example.highschool_management.dto.request.CreateTaiKhoanRequest;
import com.example.highschool_management.enums.EnumType;
import com.example.highschool_management.model.CanBo;
import com.example.highschool_management.model.TaiKhoan;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class DataInitializer {

    private final TaiKhoanDao taiKhoanDao;
    private final CanBoDao canBoDao;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.ten-dang-nhap}")
    private String adminTenDangNhap;

    @Value("${app.admin.mat-khau}")
    private String adminMatKhau;

    @Bean
    CommandLineRunner initData() {
        return args ->
                createIfNotExist(
                        new CreateTaiKhoanRequest(
                                "AD01",
                                "Quản trị trường",
                                adminTenDangNhap,
                                adminMatKhau,
                                EnumType.ADMIN));
    }

    private void createIfNotExist(CreateTaiKhoanRequest request) {
        if (taiKhoanDao.existsByTenDangNhap(request.tenDangNhap())) {
            return;
        }

        CanBo canBo =
                canBoDao.findByMaNghiepVu(request.maNghiepVu())
                        .orElseGet(
                                () -> {
                                    CanBo moi = new CanBo();
                                    moi.setMa_nghiep_vu(request.maNghiepVu());
                                    moi.setHo_ten(request.tenCanBo());
                                    return canBoDao.save(moi);
                                });

        taiKhoanDao.save(
                TaiKhoan.builder()
                        .maCanBo(canBo.getMa_dinh_danh())
                        .tenDangNhap(request.tenDangNhap())
                        .matKhauDaBam(passwordEncoder.encode(request.matKhau()))
                        .vaiTro(request.vaiTro().name())
                        .dangHoatDong(true)
                        .build());

        log.info("Đã tạo tài khoản '{}' vai trò {}", request.tenDangNhap(), request.vaiTro());
    }
}
