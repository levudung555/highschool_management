package com.example.highschool_management.dao;

import com.example.highschool_management.model.CanBo;

import java.util.Optional;

public interface CanBoDao {
    Optional<CanBo> findByMaNghiepVu(String maNghiepVu);
    CanBo save(CanBo canBo);
}
