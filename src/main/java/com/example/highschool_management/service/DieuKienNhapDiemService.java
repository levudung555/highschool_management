package com.example.highschool_management.service;

import com.example.highschool_management.enums.TrangThaiDotNhapDiem;
import com.example.highschool_management.model.DotNhapDiem;
import java.util.List;

public interface DieuKienNhapDiemService {
    TrangThaiDotNhapDiem xacDinhTrangThai(DotNhapDiem dotNhapDiem);

    boolean duocPhepNhapDiem(Long maDotNhapDiem, Long maCotDiem);

    void kiemTraDieuKienNhapDiem(Long maDotNhapDiem, Long maCotDiem);

    void kiemTraDieuKienNhapDiem(Long maDotNhapDiem, List<Long> maCotDiem);
}
